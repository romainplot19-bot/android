using UnityEngine;

public sealed class TouchControls : MonoBehaviour
{
    public float Steer { get; private set; }
    public float Throttle { get; private set; }
    public float Brake { get; private set; }
    public bool RestartRequested { get; private set; }

    private bool restartWasActive;

    private float ButtonSize
    {
        get { return Mathf.Clamp(Screen.height * 0.22f, 56f, 100f); }
    }

    private Rect LeftRect
    {
        get
        {
            float size = ButtonSize;
            return new Rect(20f, Screen.height - size - 20f, size, size);
        }
    }

    private Rect RightRect
    {
        get
        {
            float size = ButtonSize;
            return new Rect(20f + size + 12f, Screen.height - size - 20f, size, size);
        }
    }

    private Rect ThrottleRect
    {
        get
        {
            float size = ButtonSize;
            float width = size * 1.25f;
            return new Rect(Screen.width - width - 20f, Screen.height - size - 20f, width, size);
        }
    }

    private Rect BrakeRect
    {
        get
        {
            float size = ButtonSize;
            float width = size * 1.25f;
            return new Rect(Screen.width - width * 2f - 32f, Screen.height - size - 20f, width, size);
        }
    }

    private Rect RestartRect
    {
        get { return new Rect(Screen.width - 152f, 20f, 132f, 48f); }
    }

    private void Update()
    {
        Steer = 0f;
        Throttle = 0f;
        Brake = 0f;
        bool restartActive = false;

        if (Input.GetKey(KeyCode.A) || Input.GetKey(KeyCode.Q) || Input.GetKey(KeyCode.LeftArrow))
        {
            Steer -= 1f;
        }

        if (Input.GetKey(KeyCode.D) || Input.GetKey(KeyCode.RightArrow))
        {
            Steer += 1f;
        }

        if (Input.GetKey(KeyCode.W) || Input.GetKey(KeyCode.Z) || Input.GetKey(KeyCode.UpArrow))
        {
            Throttle = 1f;
        }

        if (Input.GetKey(KeyCode.S) || Input.GetKey(KeyCode.DownArrow))
        {
            Brake = 1f;
        }

        for (int i = 0; i < Input.touchCount; i++)
        {
            Touch touch = Input.GetTouch(i);
            if (touch.phase == TouchPhase.Ended || touch.phase == TouchPhase.Canceled)
            {
                continue;
            }

            ApplyPoint(ToGuiPoint(touch.position), ref restartActive);
        }

        if (Input.touchCount == 0 && Input.GetMouseButton(0))
        {
            ApplyPoint(ToGuiPoint(Input.mousePosition), ref restartActive);
        }

        if ((restartActive && !restartWasActive) ||
            Input.GetKeyDown(KeyCode.Return) ||
            Input.GetKeyDown(KeyCode.Space))
        {
            RestartRequested = true;
        }

        restartWasActive = restartActive;
    }

    public void ConsumeRestart()
    {
        RestartRequested = false;
    }

    private void ApplyPoint(Vector2 point, ref bool restartActive)
    {
        if (LeftRect.Contains(point))
        {
            Steer = -1f;
        }

        if (RightRect.Contains(point))
        {
            Steer = 1f;
        }

        if (ThrottleRect.Contains(point))
        {
            Throttle = 1f;
        }

        if (BrakeRect.Contains(point))
        {
            Brake = 1f;
        }

        if (RestartRect.Contains(point))
        {
            restartActive = true;
        }
    }

    private static Vector2 ToGuiPoint(Vector2 point)
    {
        return new Vector2(point.x, Screen.height - point.y);
    }

    private void OnGUI()
    {
        DrawButton(LeftRect, "<");
        DrawButton(RightRect, ">");
        DrawButton(BrakeRect, "FREIN");
        DrawButton(ThrottleRect, "GAZ");
        DrawButton(RestartRect, "RECOMMENCER");
    }

    private static void DrawButton(Rect rect, string text)
    {
        Color previous = GUI.color;
        GUI.color = new Color(0.1f, 0.1f, 0.1f, 0.55f);
        GUI.Box(rect, GUIContent.none);
        GUI.color = previous;

        GUIStyle style = new GUIStyle(GUI.skin.label);
        style.alignment = TextAnchor.MiddleCenter;
        style.fontSize = 24;
        style.normal.textColor = Color.white;
        GUI.Label(rect, text, style);
    }
}
