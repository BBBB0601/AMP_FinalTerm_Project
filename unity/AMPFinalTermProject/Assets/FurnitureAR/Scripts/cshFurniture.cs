using System.Collections.Generic;
using TMPro;
using UnityEngine;

public class cshFurniture : MonoBehaviour
{
    public string furnitureName;   // 이름 

    // 치수는 m 단위 (Android가 cm → m 로 바꾼 FurnitureConfig를 보냄, SFR-001)
    public float width = 1.2f;     // 가로 W → X축
    public float depth = 0.6f;     // 깊이 D → Z축
    public float height = 0.75f;   // 높이 H → Y축

    public const float minSize = 0.1f;          // 10cm  (SFR-001 입력 범위)
    public const float maxSize = 3.0f;          // 300cm
    public const float clearanceDepth = 0.6f;   // 통행 동선 60cm (SFR-006)

    [Header("구성 요소 (비어 있으면 실행 중에 만듦)")]
    public MeshFilter bodyFilter;    // 반투명 박스 (이 오브젝트)
    public MeshFilter edgeFilter;    // 모서리 윤곽선 (자식 Edges)
    public BoxCollider boxCollider;  // 충돌 영역
    public MeshFilter guideFilter;   // 전면 바닥 동선 가이드 (자식 ClearanceGuide)

    [Header("동선 가이드 (SFR-006)")]
    public bool guideAllSides = false;       // false: 앞면만 W x 60cm (보고서 사양) / true: 사방 60cm (팀 합의 시)
    public Material guideGridMaterial;       // 노란 점선 격자 머티리얼 (ClearanceGuide.mat). 비어 있으면 단색 노랑

    [Header("모서리 윤곽선")]
    public float edgeThickness = 0.008f;   // 모서리 막대 굵기 8mm (선(Lines)은 폰에서 1픽셀로만 그려져서 막대로 만듦)

    [Header("치수 라벨 (SFR-003)")]
    public TextMeshPro widthLabel;   // 가로 치수 (윗면 앞 모서리 위, 예: W 120cm)
    public TextMeshPro heightLabel;  // 높이 치수 (앞 왼쪽 세로 모서리 옆, 예: H 75cm)
    public TextMeshPro depthLabel;   // 깊이 치수 (윗면 오른쪽 모서리 옆, 예: D 60cm). 비어 있으면 가로 라벨을 복사해서 만듦
    public float depthLabelScale = 0.7f;   // 깊이 라벨 크기 (가로/높이 라벨 대비 배율)
    public float labelGap = 0.05f;   // 모서리에서 라벨까지 5cm 띄움 (둥근 배경이 모서리를 가리지 않게)
    public Material labelBackgroundMaterial;   // 라벨 뒤 둥근 배경 (LabelBackground.mat)

    [Header("색")]
    public Color safeColor = new Color(0.0f, 0.85f, 0.8f, 0.22f);       // 안전: 청록 반투명
    public Color collidingColor = new Color(1.0f, 0.1f, 0.1f, 0.45f);   // 충돌: 빨강
    public Color guideColor = new Color(1.0f, 0.85f, 0.0f, 0.4f);       // 동선: 노랑
    public Color safeEdgeColor = new Color(0.75f, 1.0f, 0.96f, 1.0f);   // 안전일 때 모서리: 밝은 청록
    public Color collidingEdgeColor = new Color(1.0f, 0.3f, 0.25f, 1.0f); // 충돌일 때 모서리: 빨강
    public Color labelBackColor = new Color(0.08f, 0.1f, 0.12f, 0.72f);   // 라벨 배경: 어두운 반투명
    public Color collidingLabelBackColor = new Color(0.7f, 0.08f, 0.08f, 0.8f); // 충돌일 때 라벨 배경

    public bool isPlaced = false;     // "배치하기"로 고정됐는지
    public bool isColliding = false;  // 지금 벽/다른 가구와 겹쳐 있는지 (cshCollisionChecker가 판정)

    private Mesh bodyMesh;
    private Mesh edgeMesh;
    private Mesh guideMesh;
    private Material bodyMaterial;
    private Material guideMaterial;
    private Material edgeMaterial;
    private Material labelBackMaterial;
    private List<Mesh> labelBackMeshes = new List<Mesh>();

    // 치수를 바꾸고 박스를 다시 만듦. 잘못된 치수면 false (원래 모양 유지)
    public bool SetSize(float w, float d, float h)
    {
        if (IsValidSize(w, d, h) == false)
        {
            Debug.Log("잘못된 치수(m): " + w + " x " + d + " x " + h + " (0.1 ~ 3.0m만 가능)");
            return false;
        }

        width = w;
        depth = d;
        height = h;

        MakeBox();
        MakeCollider();
        MakeGuide();
        MakeLabels();
        return true;
    }

    public static bool IsValidSize(float w, float d, float h)
    {
        return IsValidAxis(w) && IsValidAxis(d) && IsValidAxis(h);
    }

    static bool IsValidAxis(float m)
    {
        // NaN은 어떤 비교를 해도 false라서 이 검사로 함께 걸러짐
        return m >= minSize && m <= maxSize;
    }

    // ---------- 3D 체적 메시 ----------

    void MakeBox()
    {
        float x = width * 0.5f;   // 가로의 절반
        float z = depth * 0.5f;   // 깊이의 절반
        float y = height;         // 바닥이 0이라 높이 그대로

        // 정점 8개. 피벗(0,0,0)이 바닥면 가운데라서 AR 바닥에 그대로 놓을 수 있음
        //      7-------6
        //     /|      /|      윗면 4,5,6,7
        //    4-------5 |
        //    | 3-----|-2      바닥 0,1,2,3
        //    |/      |/       앞면(-Z, 사용자 쪽)이 0,1,5,4
        //    0-------1
        Vector3[] vertices = new Vector3[]
        {
            new Vector3(-x, 0.0f, -z),
            new Vector3(x, 0.0f, -z),
            new Vector3(x, 0.0f, z),
            new Vector3(-x, 0.0f, z),
            new Vector3(-x, y, -z),
            new Vector3(x, y, -z),
            new Vector3(x, y, z),
            new Vector3(-x, y, z),
        };

        // 면 6개 x 삼각형 2개. 바깥에서 봤을 때 시계 방향으로 이어야 보임
        int[] triangles = new int[]
        {
            0, 4, 5,  0, 5, 1,  // 앞 (-Z)
            1, 5, 6,  1, 6, 2,  // 오른쪽 (+X)
            2, 6, 7,  2, 7, 3,  // 뒤 (+Z)
            3, 7, 4,  3, 4, 0,  // 왼쪽 (-X)
            4, 7, 6,  4, 6, 5,  // 위 (+Y)
            1, 2, 3,  1, 3, 0,  // 아래 (-Y)
        };

        // 처음 한 번만 new Mesh, 이후에는 같은 메시를 고쳐 씀 (치수 바꿀 때마다 새로 만들면 메모리 낭비)
        if (bodyMesh == null)
        {
            bodyMesh = new Mesh();
            bodyMesh.name = "FurnitureBox";
        }
        bodyMesh.Clear();
        bodyMesh.vertices = vertices;
        bodyMesh.triangles = triangles;
        bodyMesh.RecalculateNormals();
        bodyMesh.RecalculateBounds();

        if (bodyFilter == null)
        {
            bodyFilter = GetComponent<MeshFilter>();
        }
        bodyFilter.sharedMesh = bodyMesh;

        // 반투명 머티리얼은 가구마다 따로 복사해서 써야 한 가구만 빨갛게 바꿀 수 있음
        MeshRenderer bodyRenderer = bodyFilter.GetComponent<MeshRenderer>();
        if (bodyMaterial == null && bodyRenderer.sharedMaterial != null)
        {
            bodyMaterial = new Material(bodyRenderer.sharedMaterial);
            bodyRenderer.sharedMaterial = bodyMaterial;
        }
        // 모서리 12개를 얇은 막대로 (정점 2개씩 이어서 막대 하나)
        if (edgeFilter != null)
        {
            int[] lines = new int[]
            {
                0, 1, 1, 2, 2, 3, 3, 0,  // 바닥 4개
                4, 5, 5, 6, 6, 7, 7, 4,  // 윗면 4개
                0, 4, 1, 5, 2, 6, 3, 7,  // 기둥 4개
            };

            edgeVertices.Clear();
            edgeTriangles.Clear();
            for (int i = 0; i < lines.Length; i += 2)
            {
                AddEdgeBar(vertices[lines[i]], vertices[lines[i + 1]], triangles);
            }

            if (edgeMesh == null)
            {
                edgeMesh = new Mesh();
                edgeMesh.name = "FurnitureEdges";
            }
            edgeMesh.Clear();
            edgeMesh.SetVertices(edgeVertices);
            edgeMesh.SetTriangles(edgeTriangles, 0);
            edgeMesh.RecalculateNormals();
            edgeMesh.RecalculateBounds();
            edgeFilter.sharedMesh = edgeMesh;

            // 모서리 색도 충돌 상태에 따라 바꾸므로 가구마다 머티리얼 복사
            MeshRenderer edgeRenderer = edgeFilter.GetComponent<MeshRenderer>();
            if (edgeMaterial == null && edgeRenderer.sharedMaterial != null)
            {
                edgeMaterial = new Material(edgeRenderer.sharedMaterial);
                edgeRenderer.sharedMaterial = edgeMaterial;
            }
        }

        UpdateColor();
    }

    private List<Vector3> edgeVertices = new List<Vector3>();
    private List<int> edgeTriangles = new List<int>();

    // a에서 b까지 굵기 edgeThickness인 막대(작은 직육면체) 하나 추가
    // 박스와 같은 정점 순서/삼각형 순서를 써서, 막대 방향으로 늘린 작은 박스를 만듦
    void AddEdgeBar(Vector3 a, Vector3 b, int[] boxTriangles)
    {
        float t = edgeThickness * 0.5f;
        Vector3 dir = (b - a).normalized;

        // 막대 방향과 수직인 두 축 (박스 모서리는 X/Y/Z축 방향뿐이라 위쪽 또는 오른쪽으로 하나 고름)
        Vector3 side = Vector3.Cross(dir, Vector3.up);
        if (side.sqrMagnitude < 0.01f)
        {
            side = Vector3.Cross(dir, Vector3.right);
        }
        side = side.normalized;
        Vector3 up = Vector3.Cross(dir, side).normalized;   // side x up = dir 이 되어야 박스와 면 방향이 같음

        // 끝을 굵기의 절반만큼 늘려서 꼭짓점에서 막대끼리 빈틈 없이 만나게 함
        Vector3 start = a - dir * t;
        Vector3 end = b + dir * t;

        // MakeBox의 정점 순서와 같게: X → side, Y → up, Z → dir 방향
        int first = edgeVertices.Count;
        edgeVertices.Add(start - side * t - up * t);
        edgeVertices.Add(start + side * t - up * t);
        edgeVertices.Add(end + side * t - up * t);
        edgeVertices.Add(end - side * t - up * t);
        edgeVertices.Add(start - side * t + up * t);
        edgeVertices.Add(start + side * t + up * t);
        edgeVertices.Add(end + side * t + up * t);
        edgeVertices.Add(end - side * t + up * t);

        for (int i = 0; i < boxTriangles.Length; i++)
        {
            edgeTriangles.Add(first + boxTriangles[i]);
        }
    }

    // 충돌 영역을 박스 크기에 맞춤. 없으면 붙임
    void MakeCollider()
    {
        if (boxCollider == null)
        {
            boxCollider = gameObject.AddComponent<BoxCollider>();
        }
        boxCollider.size = new Vector3(width, height, depth);
        boxCollider.center = new Vector3(0.0f, height * 0.5f, 0.0f);
        boxCollider.isTrigger = true;  // 물리로 밀려나지 않고 겹침만 검사
    }

    // ---------- SFR-006: 통행 동선 가이드 (앞면 W x 60cm, 또는 사방 60cm) ----------

    // 가이드 메시를 만들 때 사각형 정보를 모아 두는 목록
    private List<Vector3> guideVertices = new List<Vector3>();
    private List<Vector2> guideUv = new List<Vector2>();
    private List<Vector2> guideSize = new List<Vector2>();
    private List<Color> guideEdges = new List<Color>();
    private List<int> guideTriangles = new List<int>();

    void MakeGuide()
    {
        if (guideFilter == null)
        {
            GameObject guide = new GameObject("ClearanceGuide");
            guide.transform.SetParent(transform, false);
            guideFilter = guide.AddComponent<MeshFilter>();
            MeshRenderer guideRenderer = guide.AddComponent<MeshRenderer>();
            guideRenderer.shadowCastingMode = UnityEngine.Rendering.ShadowCastingMode.Off;
            guideRenderer.receiveShadows = false;

            if (guideGridMaterial != null)
            {
                // 노란 점선 격자 셰이더 (모든 가구가 같은 머티리얼을 함께 씀)
                guideRenderer.sharedMaterial = guideGridMaterial;
            }
            else if (bodyMaterial != null)
            {
                // 격자 머티리얼이 없으면 박스와 같은 반투명 셰이더를 노란색으로 복사해서 사용
                guideMaterial = new Material(bodyMaterial);
                guideMaterial.color = guideColor;
                guideRenderer.sharedMaterial = guideMaterial;
            }
        }

        float x = width * 0.5f;
        float z = depth * 0.5f;
        float c = clearanceDepth;  // 60cm

        guideVertices.Clear();
        guideUv.Clear();
        guideSize.Clear();
        guideEdges.Clear();
        guideTriangles.Clear();

        if (guideAllSides == false)
        {
            // 앞면(사용자 쪽, -Z)만: 가로 W x 60cm, 테두리 4변 모두 점선
            AddGuideRect(-x, x, -z - c, -z, true, true, true, true);
        }
        else
        {
            // 사방 60cm: 앞/뒤 띠는 모서리까지 포함해 넓게, 좌/우 띠는 그 사이만
            // 띠끼리 맞닿는 변은 테두리를 그리지 않음 (바깥 둘레와 가구 쪽 변만 점선)
            AddGuideRect(-x - c, x + c, -z - c, -z, true, true, true, true);   // 앞
            AddGuideRect(-x - c, x + c, z, z + c, true, true, true, true);     // 뒤
            AddGuideRect(-x - c, -x, -z, z, true, true, false, false);         // 왼쪽
            AddGuideRect(x, x + c, -z, z, true, true, false, false);           // 오른쪽
        }

        if (guideMesh == null)
        {
            guideMesh = new Mesh();
            guideMesh.name = "ClearanceGuide";
        }
        guideMesh.Clear();
        guideMesh.SetVertices(guideVertices);
        guideMesh.SetUVs(0, guideUv);       // 사각형 안에서의 위치 (m)
        guideMesh.SetUVs(1, guideSize);     // 사각형 크기 (m)
        guideMesh.SetColors(guideEdges);    // 점선 테두리를 그릴 변
        guideMesh.SetTriangles(guideTriangles, 0);
        guideMesh.RecalculateNormals();
        guideMesh.RecalculateBounds();
        guideFilter.sharedMesh = guideMesh;
    }

    // 바닥에 사각형 하나 추가 (xMin~xMax, zMin~zMax). left/right/near/far: 그 변에 점선 테두리를 그릴지
    void AddGuideRect(float xMin, float xMax, float zMin, float zMax, bool left, bool right, bool near, bool far)
    {
        float y = 0.005f;  // 바닥과 겹쳐 깜빡이지 않게 5mm 띄움
        float w = xMax - xMin;
        float d = zMax - zMin;
        int start = guideVertices.Count;

        guideVertices.Add(new Vector3(xMin, y, zMin));
        guideVertices.Add(new Vector3(xMin, y, zMax));
        guideVertices.Add(new Vector3(xMax, y, zMax));
        guideVertices.Add(new Vector3(xMax, y, zMin));

        guideUv.Add(new Vector2(0.0f, 0.0f));
        guideUv.Add(new Vector2(0.0f, d));
        guideUv.Add(new Vector2(w, d));
        guideUv.Add(new Vector2(w, 0.0f));

        // r=왼쪽, g=오른쪽, b=아래(zMin), a=위(zMax)
        Color edges = new Color(left ? 1.0f : 0.0f, right ? 1.0f : 0.0f, near ? 1.0f : 0.0f, far ? 1.0f : 0.0f);
        for (int i = 0; i < 4; i++)
        {
            guideSize.Add(new Vector2(w, d));
            guideEdges.Add(edges);
        }

        // 위에서 봤을 때 시계 방향
        guideTriangles.Add(start + 0);
        guideTriangles.Add(start + 1);
        guideTriangles.Add(start + 2);
        guideTriangles.Add(start + 0);
        guideTriangles.Add(start + 2);
        guideTriangles.Add(start + 3);
    }

    // Android "동선 가이드" 스위치로 켜고 끔
    public void ShowGuide(bool show)
    {
        if (guideFilter != null)
        {
            guideFilter.gameObject.SetActive(show);
        }
    }

    // ---------- 치수 라벨 ----------

    // 가로/깊이/높이 모서리에 실제 치수(cm)를 표시. 라벨은 cshLookCamera로 항상 카메라를 바라봄
    void MakeLabels()
    {
        float x = width * 0.5f;
        float z = -depth * 0.5f;   // 앞면(사용자 쪽)

        // 깊이 라벨이 없으면 가로 라벨을 복사해서 만듦 (배경을 붙이기 전에 복사해야 배경이 두 번 생기지 않음)
        if (depthLabel == null && widthLabel != null)
        {
            depthLabel = Instantiate(widthLabel, widthLabel.transform.parent);
            depthLabel.name = "DepthLabel";
            depthLabel.transform.localScale = Vector3.one * depthLabelScale;   // 보조 치수라 가로/높이보다 작게
        }

        if (widthLabel != null)
        {
            widthLabel.text = "W " + ToCmText(width);
            // 윗면 앞 모서리 가운데 바로 위 (기준점을 글자 아래쪽 가운데로 → 글자가 모서리 위로 올라감)
            widthLabel.rectTransform.pivot = new Vector2(0.5f, 0.0f);
            widthLabel.transform.localPosition = new Vector3(0.0f, height + labelGap, z);
            MakeLabelBackground(widthLabel);
        }

        if (heightLabel != null)
        {
            heightLabel.text = "H " + ToCmText(height);
            // 앞 왼쪽 세로 모서리 가운데 옆 (기준점을 글자 오른쪽 끝으로 → 글자가 모서리 바깥쪽으로 뻗음)
            heightLabel.rectTransform.pivot = new Vector2(1.0f, 0.5f);
            heightLabel.transform.localPosition = new Vector3(-x - labelGap, height * 0.5f, z);
            MakeLabelBackground(heightLabel);
        }

        if (depthLabel != null)
        {
            depthLabel.text = "D " + ToCmText(depth);
            // 윗면 오른쪽 모서리 가운데에서 바깥쪽(오른쪽 위)으로 뻗게 둠 → 가운데에 있는 가로 라벨과 겹치지 않음
            depthLabel.rectTransform.pivot = new Vector2(0.0f, 0.0f);
            depthLabel.transform.localPosition = new Vector3(x + labelGap * 0.5f, height + labelGap, 0.0f);
            MakeLabelBackground(depthLabel);
        }

        UpdateColor();
    }

    // 라벨 글자 크기에 맞춘 둥근 배경(알약 모양)을 라벨 뒤에 만듦. 밝은 벽/바닥 위에서도 글자가 잘 보이게 함
    void MakeLabelBackground(TextMeshPro label)
    {
        if (labelBackgroundMaterial == null)
        {
            return;
        }

        // 라벨마다 Background 자식을 한 번만 만들고, 이후에는 메시만 고쳐 씀
        Transform back = label.transform.Find("Background");
        MeshFilter backFilter;
        if (back == null)
        {
            GameObject backObj = new GameObject("Background");
            backObj.transform.SetParent(label.transform, false);
            backFilter = backObj.AddComponent<MeshFilter>();
            MeshRenderer backRenderer = backObj.AddComponent<MeshRenderer>();
            backRenderer.shadowCastingMode = UnityEngine.Rendering.ShadowCastingMode.Off;
            backRenderer.receiveShadows = false;

            // 충돌 시 이 가구의 라벨 배경만 빨갛게 바꾸려고 가구마다 머티리얼 하나를 복사해서 함께 씀
            if (labelBackMaterial == null)
            {
                labelBackMaterial = new Material(labelBackgroundMaterial);
            }
            backRenderer.sharedMaterial = labelBackMaterial;

            // 투명한 것끼리 그리는 순서: 박스 → 배경 → 글자
            backRenderer.sortingOrder = 1;
            label.sortingOrder = 2;
        }
        else
        {
            backFilter = back.GetComponent<MeshFilter>();
        }

        // 바뀐 글자로 크기를 다시 계산
        label.ForceMeshUpdate();
        Bounds bounds = label.textBounds;
        float padX = bounds.size.y * 0.55f;
        float padY = bounds.size.y * 0.35f;
        float w = bounds.size.x + padX * 2.0f;
        float h = bounds.size.y + padY * 2.0f;

        Mesh mesh = backFilter.sharedMesh;
        if (mesh == null)
        {
            mesh = new Mesh();
            mesh.name = "LabelBackground";
            labelBackMeshes.Add(mesh);
            backFilter.sharedMesh = mesh;
        }
        MakeRoundRect(mesh, w, h, h * 0.5f);

        // 글자 가운데에 맞추고, 글자보다 2mm 뒤(카메라 반대쪽)에 둠
        backFilter.transform.localPosition = new Vector3(bounds.center.x, bounds.center.y, 0.002f);
    }

    // 가운데 점에서 둘레를 따라 부채꼴 삼각형으로 채운 둥근 사각형 (r = 모서리 반지름)
    void MakeRoundRect(Mesh mesh, float w, float h, float r)
    {
        const int segments = 6;   // 모서리 하나를 6조각으로
        float hx = w * 0.5f - r;
        float hy = h * 0.5f - r;
        Vector2[] corners = new Vector2[] { new Vector2(hx, hy), new Vector2(-hx, hy), new Vector2(-hx, -hy), new Vector2(hx, -hy) };

        List<Vector3> verts = new List<Vector3>();
        List<int> tris = new List<int>();
        verts.Add(Vector3.zero);
        for (int c = 0; c < 4; c++)
        {
            for (int s = 0; s <= segments; s++)
            {
                float angle = (c * 90.0f + s * 90.0f / segments) * Mathf.Deg2Rad;
                verts.Add(new Vector3(corners[c].x + Mathf.Cos(angle) * r, corners[c].y + Mathf.Sin(angle) * r, 0.0f));
            }
        }
        int count = verts.Count - 1;
        for (int i = 0; i < count; i++)
        {
            tris.Add(0);
            tris.Add(1 + i);
            tris.Add(1 + (i + 1) % count);
        }

        mesh.Clear();
        mesh.SetVertices(verts);
        mesh.SetTriangles(tris, 0);
        mesh.RecalculateNormals();
        mesh.RecalculateBounds();
    }

    // 0.75 → "75cm" (Android 입력이 cm 정수라 반올림해서 표시)
    public static string ToCmText(float meters)
    {
        return Mathf.RoundToInt(meters * 100.0f) + "cm";
    }

    // 치수 라벨 켜고 끄기
    public void ShowLabels(bool show)
    {
        if (widthLabel != null)
        {
            widthLabel.gameObject.SetActive(show);
        }
        if (heightLabel != null)
        {
            heightLabel.gameObject.SetActive(show);
        }
        if (depthLabel != null)
        {
            depthLabel.gameObject.SetActive(show);
        }
    }

    // ---------- 충돌 표시 (판정은 cshCollisionChecker) ----------

    // 충돌 상태를 바꾸고 색을 바꿈 (안전: 청록 / 충돌: 빨강)
    public void SetColliding(bool colliding)
    {
        isColliding = colliding;
        UpdateColor();
    }

    // 박스 면, 모서리, 라벨 배경 색을 충돌 상태에 맞춤
    void UpdateColor()
    {
        if (bodyMaterial != null)
        {
            if (isColliding)
            {
                bodyMaterial.color = collidingColor;
            }
            else
            {
                bodyMaterial.color = safeColor;
            }
        }

        if (edgeMaterial != null)
        {
            if (isColliding)
            {
                edgeMaterial.color = collidingEdgeColor;
            }
            else
            {
                edgeMaterial.color = safeEdgeColor;
            }
        }

        if (labelBackMaterial != null)
        {
            if (isColliding)
            {
                labelBackMaterial.color = collidingLabelBackColor;
            }
            else
            {
                labelBackMaterial.color = labelBackColor;
            }
        }
    }

    // 직접 만든 메시/머티리얼은 오브젝트를 지워도 남아 있으므로 같이 지움
    void OnDestroy()
    {
        DestroyIfExists(bodyMesh);
        DestroyIfExists(edgeMesh);
        DestroyIfExists(guideMesh);
        DestroyIfExists(bodyMaterial);
        DestroyIfExists(guideMaterial);
        DestroyIfExists(edgeMaterial);
        DestroyIfExists(labelBackMaterial);
        for (int i = 0; i < labelBackMeshes.Count; i++)
        {
            DestroyIfExists(labelBackMeshes[i]);
        }
    }

    void DestroyIfExists(Object target)
    {
        if (target != null)
        {
            Destroy(target);
        }
    }
}
