using System;
using System.IO;
using System.Threading;
using System.Threading.Tasks;
using GLTFast;
using UnityEngine;

namespace RoomFitAR.AR
{
    /// <summary>
    /// [SFR-008] 런타임 GLB(.glb) 3D 모델을 비동기 로드하여 기존 cshFurniture(BoxCollider·치수 라벨·60cm 동선 가이드)에 결합한다.
    /// - 로드 성공 시: 입력된 W x D x H(m) 실측 치수에 맞춰 자동 리스케일링하고 바닥 피벗(min.y = 0) 및 XZ 중심을 정렬한다.
    /// - 평소에는 반투명 박스(bodyRenderer)를 숨겨 3D 모델을 선명하게 보여주고, 충돌 발생 시 빨간 경고 박스를 다시 표시한다.
    /// - 로드 실패 시: 기존 절차적 박스 체적(SFR-003)으로 자동 폴백한다.
    /// </summary>
    [DisallowMultipleComponent]
    public class RuntimeGlbModelLoader : MonoBehaviour
    {
        private cshFurniture targetFurniture;
        private MeshRenderer bodyBoxRenderer;
        private GltfImport gltfImport;
        private GameObject modelContainer;
        private CancellationTokenSource loadCts;

        private bool isModelLoaded;
        private bool lastKnownCollisionState;

        public bool IsModelLoaded => isModelLoaded;

        public void LoadModel(
            cshFurniture furniture,
            string modelPath,
            Vector3 targetSizeMeters,
            bool preserveAspectRatio = false,
            Action<bool, string> onCompleted = null)
        {
            targetFurniture = furniture;
            bodyBoxRenderer = furniture != null && furniture.bodyFilter != null
                ? furniture.bodyFilter.GetComponent<MeshRenderer>()
                : GetComponent<MeshRenderer>();

            CancelAndCleanup();

            if (string.IsNullOrWhiteSpace(modelPath))
            {
                onCompleted?.Invoke(false, "모델 경로가 비어 있습니다.");
                return;
            }

            loadCts = new CancellationTokenSource();
            _ = LoadModelInternalAsync(modelPath.Trim(), targetSizeMeters, preserveAspectRatio, onCompleted, loadCts.Token);
        }

        private async Task LoadModelInternalAsync(
            string modelPath,
            Vector3 targetSizeMeters,
            bool preserveAspectRatio,
            Action<bool, string> onCompleted,
            CancellationToken token)
        {
            GltfImport import = null;
            try
            {
                import = new GltfImport();
                bool loaded = await LoadGltfDataAsync(import, modelPath, token);

                if (token.IsCancellationRequested || this == null)
                {
                    import.Dispose();
                    return;
                }

                if (!loaded)
                {
                    import.Dispose();
                    string error = $"GLB 파싱 실패: {modelPath}";
                    Debug.LogWarning($"[RuntimeGlbModelLoader] {error} (기본 박스로 폴백)");
                    onCompleted?.Invoke(false, error);
                    return;
                }

                GameObject container = new GameObject("GlbModelContainer");
                container.transform.SetParent(transform, false);
                container.transform.localPosition = Vector3.zero;
                container.transform.localRotation = Quaternion.identity;
                container.transform.localScale = Vector3.one;

                bool instantiated = await import.InstantiateMainSceneAsync(container.transform, token);

                if (token.IsCancellationRequested || this == null)
                {
                    Destroy(container);
                    import.Dispose();
                    return;
                }

                if (!instantiated)
                {
                    Destroy(container);
                    import.Dispose();
                    string error = $"GLB 씬 인스턴스화 실패: {modelPath}";
                    Debug.LogWarning($"[RuntimeGlbModelLoader] {error} (기본 박스로 폴백)");
                    onCompleted?.Invoke(false, error);
                    return;
                }

                gltfImport = import;
                modelContainer = container;

                if (!NormalizeModelTransform(modelContainer.transform, targetSizeMeters, preserveAspectRatio))
                {
                    Debug.LogWarning($"[RuntimeGlbModelLoader] 메시 바운드를 찾을 수 없어 정규화를 건너뜁니다: {modelPath}");
                }

                isModelLoaded = true;
                lastKnownCollisionState = targetFurniture != null && targetFurniture.isColliding;
                ApplyBodyBoxVisibility(lastKnownCollisionState);

                Debug.Log($"[RuntimeGlbModelLoader] GLB 모델 로드 및 치수 정규화 완료: {modelPath} -> 목표 크기({targetSizeMeters.x:F2}m x {targetSizeMeters.z:F2}m x {targetSizeMeters.y:F2}m)");
                onCompleted?.Invoke(true, "3D 모델 로드 완료");
            }
            catch (OperationCanceledException)
            {
                import?.Dispose();
            }
            catch (Exception ex)
            {
                import?.Dispose();
                string error = $"GLB 로드 예외: {ex.Message}";
                Debug.LogWarning($"[RuntimeGlbModelLoader] {error} | 경로: {modelPath} (기본 박스로 폴백)");
                onCompleted?.Invoke(false, error);
            }
        }

        private static async Task<bool> LoadGltfDataAsync(GltfImport import, string modelPath, CancellationToken token)
        {
            if (modelPath.StartsWith("http://", StringComparison.OrdinalIgnoreCase) ||
                modelPath.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            {
                return await import.Load(modelPath, cancellationToken: token);
            }

            string localPath = modelPath;
            if (localPath.StartsWith("file://", StringComparison.OrdinalIgnoreCase))
            {
                localPath = new Uri(localPath).LocalPath;
            }

            if (!File.Exists(localPath))
            {
                Debug.LogWarning($"[RuntimeGlbModelLoader] 로컬 GLB 파일이 존재하지 않습니다: {localPath}");
                return false;
            }

            byte[] data = await File.ReadAllBytesAsync(localPath, token);
            if (token.IsCancellationRequested || data == null || data.Length == 0)
            {
                return false;
            }

            Uri fileUri = new Uri(Path.GetFullPath(localPath));
            return await import.LoadGltfBinary(data, fileUri, cancellationToken: token);
        }

        /// <summary>
        /// 부모 가구 오브젝트의 월드 회전/위치와 무관하게 container 로컬 좌표계에서 정확한 바운드를 계산해
        /// targetSizeMeters(X=width, Y=height, Z=depth)에 맞추고 바닥(min.y = 0) 및 XZ 중심(0, 0)을 정렬한다.
        /// </summary>
        private static bool NormalizeModelTransform(Transform container, Vector3 targetSizeMeters, bool preserveAspectRatio)
        {
            if (!TryCalculateLocalBounds(container, out Bounds localBounds))
            {
                return false;
            }

            Vector3 rawSize = localBounds.size;
            if (rawSize.x <= 1e-5f || rawSize.y <= 1e-5f || rawSize.z <= 1e-5f)
            {
                return false;
            }

            Vector3 scale;
            if (preserveAspectRatio)
            {
                float uniformScale = Mathf.Min(
                    targetSizeMeters.x / rawSize.x,
                    targetSizeMeters.y / rawSize.y,
                    targetSizeMeters.z / rawSize.z);
                scale = new Vector3(uniformScale, uniformScale, uniformScale);
            }
            else
            {
                scale = new Vector3(
                    targetSizeMeters.x / rawSize.x,
                    targetSizeMeters.y / rawSize.y,
                    targetSizeMeters.z / rawSize.z);
            }

            container.localScale = scale;
            container.localPosition = new Vector3(
                -localBounds.center.x * scale.x,
                -localBounds.min.y * scale.y,
                -localBounds.center.z * scale.z);

            return true;
        }

        private static bool TryCalculateLocalBounds(Transform container, out Bounds combinedBounds)
        {
            combinedBounds = default;
            bool hasBounds = false;

            MeshFilter[] meshFilters = container.GetComponentsInChildren<MeshFilter>(true);
            for (int i = 0; i < meshFilters.Length; i++)
            {
                MeshFilter mf = meshFilters[i];
                if (mf == null || mf.sharedMesh == null)
                {
                    continue;
                }

                EncapsulateMeshBounds(container, mf.transform, mf.sharedMesh.bounds, ref combinedBounds, ref hasBounds);
            }

            SkinnedMeshRenderer[] skinnedRenderers = container.GetComponentsInChildren<SkinnedMeshRenderer>(true);
            for (int i = 0; i < skinnedRenderers.Length; i++)
            {
                SkinnedMeshRenderer smr = skinnedRenderers[i];
                if (smr == null || smr.sharedMesh == null)
                {
                    continue;
                }

                EncapsulateMeshBounds(container, smr.transform, smr.sharedMesh.bounds, ref combinedBounds, ref hasBounds);
            }

            return hasBounds;
        }

        private static void EncapsulateMeshBounds(
            Transform container,
            Transform meshTransform,
            Bounds meshLocalBounds,
            ref Bounds combinedBounds,
            ref bool hasBounds)
        {
            Vector3 min = meshLocalBounds.min;
            Vector3 max = meshLocalBounds.max;

            for (int x = 0; x < 2; x++)
            {
                for (int y = 0; y < 2; y++)
                {
                    for (int z = 0; z < 2; z++)
                    {
                        Vector3 localCorner = new Vector3(
                            x == 0 ? min.x : max.x,
                            y == 0 ? min.y : max.y,
                            z == 0 ? min.z : max.z);

                        Vector3 worldCorner = meshTransform.TransformPoint(localCorner);
                        Vector3 containerLocalCorner = container.InverseTransformPoint(worldCorner);

                        if (!hasBounds)
                        {
                            combinedBounds = new Bounds(containerLocalCorner, Vector3.zero);
                            hasBounds = true;
                        }
                        else
                        {
                            combinedBounds.Encapsulate(containerLocalCorner);
                        }
                    }
                }
            }
        }

        private void LateUpdate()
        {
            if (!isModelLoaded || targetFurniture == null)
            {
                return;
            }

            bool currentCollision = targetFurniture.isColliding;
            if (currentCollision != lastKnownCollisionState)
            {
                lastKnownCollisionState = currentCollision;
                ApplyBodyBoxVisibility(currentCollision);
            }
        }

        private void ApplyBodyBoxVisibility(bool showCollisionBox)
        {
            if (bodyBoxRenderer != null)
            {
                bodyBoxRenderer.enabled = showCollisionBox;
            }
        }

        private void CancelAndCleanup()
        {
            if (loadCts != null)
            {
                loadCts.Cancel();
                loadCts.Dispose();
                loadCts = null;
            }

            if (modelContainer != null)
            {
                Destroy(modelContainer);
                modelContainer = null;
            }

            if (gltfImport != null)
            {
                gltfImport.Dispose();
                gltfImport = null;
            }

            isModelLoaded = false;
        }

        private void OnDestroy()
        {
            CancelAndCleanup();
        }
    }
}
