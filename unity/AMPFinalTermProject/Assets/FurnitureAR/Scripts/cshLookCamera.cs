// 참고 강의: Chap3 LookAt, Chap2 Rotate
using UnityEngine;

public class cshLookCamera : MonoBehaviour
{
    [Header("화면 크기 유지")]
    public bool keepScreenSize = true;     // 멀리 있어도 글자가 너무 작아지지 않게 거리만큼 키움
    public float referenceDistance = 2.0f; // 이 거리(m)에서 원래 크기
    public float minScale = 0.7f;          // 가까이 갔을 때 최소 배율
    public float maxScale = 2.5f;          // 멀리 갔을 때 최대 배율

    private Vector3 baseScale;
    private bool hasBaseScale = false;

    void Update()
    {
        FaceCamera();
    }

    public void FaceCamera()
    {
        if (Camera.main == null)
        {
            return;
        }

        Vector3 target = Camera.main.transform.position;
        target.y = transform.position.y;  // 좌우로만 회전 (위아래로 기울지 않게)

        transform.LookAt(target);
        // 글자는 뒷면에서 보면 뒤집혀 보이므로 반 바퀴 돌려서 앞면이 카메라를 향하게 함
        transform.Rotate(0.0f, 180.0f, 0.0f);

        if (keepScreenSize)
        {
            if (hasBaseScale == false)
            {
                baseScale = transform.localScale;
                hasBaseScale = true;
            }

            float distance = Vector3.Distance(Camera.main.transform.position, transform.position);
            float scale = Mathf.Clamp(distance / referenceDistance, minScale, maxScale);
            transform.localScale = baseScale * scale;
        }
    }
}
