using UnityEngine;

public sealed class CarController : MonoBehaviour
{
    public TouchControls Controls;
    public float MaxSpeed = 26f;
    public float Acceleration = 16f;
    public float BrakeForce = 30f;
    public float ReverseAcceleration = 8f;
    public float RollingResistance = 4f;
    public float SteeringSpeed = 2.2f;

    public float Speed { get; private set; }
    public float Heading { get; private set; }
    public bool ControlsEnabled { get; set; }

    public Vector3 Forward
    {
        get { return new Vector3(Mathf.Sin(Heading), 0f, Mathf.Cos(Heading)); }
    }

    private void Awake()
    {
        if (Controls == null)
        {
            Controls = FindObjectOfType<TouchControls>();
        }

        Heading = transform.eulerAngles.y * Mathf.Deg2Rad;
        ControlsEnabled = true;
    }

    private void Update()
    {
        if (!ControlsEnabled)
        {
            return;
        }

        float deltaTime = Time.deltaTime;
        float steer = Controls != null ? Controls.Steer : 0f;
        float throttle = Controls != null ? Controls.Throttle : 0f;
        float brake = Controls != null ? Controls.Brake : 0f;

        if (brake > 0f)
        {
            if (Speed > 0.1f)
            {
                Speed = Mathf.MoveTowards(Speed, 0f, BrakeForce * deltaTime);
            }
            else
            {
                Speed = Mathf.Max(Speed - ReverseAcceleration * deltaTime, -6f);
            }
        }
        else if (throttle > 0f)
        {
            Speed = Mathf.Min(Speed + Acceleration * deltaTime, MaxSpeed);
        }
        else
        {
            Speed = Mathf.MoveTowards(Speed, 0f, RollingResistance * deltaTime);
        }

        float steeringGrip = Mathf.Clamp(Mathf.Abs(Speed) / 4f, 0f, 1f);
        float directionSign = Speed < -0.1f ? -1f : 1f;
        Heading += steer * SteeringSpeed * steeringGrip * directionSign * deltaTime;

        transform.position += Forward * Speed * deltaTime;
        transform.position = new Vector3(transform.position.x, 0.55f, transform.position.z);
        transform.rotation = Quaternion.Euler(0f, Heading * Mathf.Rad2Deg, 0f);
    }

    public void ResetAt(Vector3 position, Vector3 direction)
    {
        transform.position = new Vector3(position.x, 0.55f, position.z);
        direction.y = 0f;
        Heading = Mathf.Atan2(direction.x, direction.z);
        Speed = 0f;
        transform.rotation = Quaternion.Euler(0f, Heading * Mathf.Rad2Deg, 0f);
    }
}
