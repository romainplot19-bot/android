using System.Collections.Generic;
using UnityEngine;

public sealed class RallyGame : MonoBehaviour
{
    [SerializeField] private int samplesPerSegment = 24;
    [SerializeField] private float roadWidth = 10f;

    private TrackPath track;
    private CarController car;
    private TouchControls controls;
    private Camera followCamera;
    private MeshRenderer[] checkpointRenderers;
    private int[] checkpointIndices;
    private int nextCheckpoint;
    private float elapsed;
    private bool lapCompleted;
    private float offTrackTime;
    private Vector3 startPosition;
    private Vector3 startDirection;

    private Material roadMaterial;
    private Material lineMaterial;
    private Material groundMaterial;
    private Material trunkMaterial;
    private Material leavesMaterial;
    private Material redMaterial;
    private Material whiteMaterial;
    private Material darkMaterial;

    private void Awake()
    {
        Application.targetFrameRate = 60;
        if (Application.isMobilePlatform)
        {
            Screen.orientation = ScreenOrientation.Landscape;
            Screen.fullScreen = true;
        }

        track = new TrackPath(CreateControlPoints(), roadWidth, samplesPerSegment);
        CreateMaterials();
        CreateControls();
        CreateEnvironment();
        CreateRoad();
        CreateScenery();
        CreateCheckpoints();
        CreateCar();
        CreateCamera();
        Restart();
    }

    private void Update()
    {
        if (car == null || track == null)
        {
            return;
        }

        if (controls.RestartRequested)
        {
            controls.ConsumeRestart();
            Restart();
            return;
        }

        if (!lapCompleted)
        {
            elapsed += Time.deltaTime;
            UpdateCheckpoints();
            if (!lapCompleted)
            {
                UpdateOffTrack();
            }
        }

        UpdateCamera();
    }

    private void OnGUI()
    {
        if (car == null || checkpointIndices == null)
        {
            return;
        }

        GUI.color = new Color(0f, 0f, 0f, 0.5f);
        GUI.Box(new Rect(12f, 12f, 330f, 116f), GUIContent.none);
        GUI.color = Color.white;
        GUI.Label(new Rect(24f, 18f, 306f, 30f), "RALLY 3D  |  Temps " + FormatTime(elapsed));
        GUI.Label(new Rect(24f, 50f, 306f, 28f), "Vitesse " + Mathf.RoundToInt(Mathf.Abs(car.Speed) * 3.6f) + " km/h");
        GUI.Label(new Rect(24f, 80f, 306f, 28f), "Checkpoint " + Mathf.Min(nextCheckpoint + 1, checkpointIndices.Length) + "/" + checkpointIndices.Length);

        if (offTrackTime > 0.5f && !lapCompleted)
        {
            GUI.Label(new Rect(Screen.width * 0.5f - 100f, 100f, 200f, 40f), "Hors piste !");
        }

        if (lapCompleted)
        {
            Rect panel = new Rect(Screen.width * 0.5f - 180f, Screen.height * 0.5f - 70f, 360f, 140f);
            GUI.color = new Color(0f, 0f, 0f, 0.65f);
            GUI.Box(panel, GUIContent.none);
            GUI.color = Color.white;

            GUIStyle style = new GUIStyle(GUI.skin.label);
            style.alignment = TextAnchor.MiddleCenter;
            style.fontSize = 28;
            GUI.Label(panel, "Tour termine !\nTemps " + FormatTime(elapsed) + "\nAppuie sur RECOMMENCER", style);
        }

        GUI.color = Color.white;
    }

    private static IList<Vector3> CreateControlPoints()
    {
        return new List<Vector3>
        {
            new Vector3(0f, 0f, 0f),
            new Vector3(0f, 0f, 25f),
            new Vector3(10f, 0f, 45f),
            new Vector3(35f, 0f, 55f),
            new Vector3(60f, 0f, 45f),
            new Vector3(70f, 0f, 20f),
            new Vector3(60f, 0f, -5f),
            new Vector3(35f, 0f, -18f),
            new Vector3(10f, 0f, -18f),
            new Vector3(0f, 0f, -20f)
        };
    }

    private void CreateMaterials()
    {
        roadMaterial = CreateMaterial(new Color(0.16f, 0.17f, 0.19f));
        lineMaterial = CreateMaterial(Color.white);
        groundMaterial = CreateMaterial(new Color(0.22f, 0.48f, 0.20f));
        trunkMaterial = CreateMaterial(new Color(0.35f, 0.22f, 0.12f));
        leavesMaterial = CreateMaterial(new Color(0.12f, 0.38f, 0.16f));
        redMaterial = CreateMaterial(new Color(0.75f, 0.08f, 0.06f));
        whiteMaterial = CreateMaterial(Color.white);
        darkMaterial = CreateMaterial(new Color(0.05f, 0.05f, 0.06f));
    }

    private static Material CreateMaterial(Color color)
    {
        Shader shader = Shader.Find("Standard");
        if (shader == null)
        {
            shader = Shader.Find("Unlit/Color");
        }

        Material material = new Material(shader);
        material.color = color;
        return material;
    }

    private void CreateControls()
    {
        GameObject controlsObject = new GameObject("Commandes tactiles");
        controls = controlsObject.AddComponent<TouchControls>();
    }

    private void CreateEnvironment()
    {
        CreateCube("Sol", new Vector3(35f, -0.12f, 20f), new Vector3(300f, 0.2f, 300f), groundMaterial, null);

        GameObject sunObject = new GameObject("Soleil");
        Light sun = sunObject.AddComponent<Light>();
        sun.type = LightType.Directional;
        sun.intensity = 1.1f;
        sunObject.transform.rotation = Quaternion.Euler(50f, -30f, 0f);

        RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Flat;
        RenderSettings.ambientLight = new Color(0.55f, 0.55f, 0.55f);
    }

    private void CreateRoad()
    {
        GameObject roadObject = new GameObject("Route");
        MeshFilter meshFilter = roadObject.AddComponent<MeshFilter>();
        MeshRenderer meshRenderer = roadObject.AddComponent<MeshRenderer>();
        meshFilter.mesh = track.CreateRoadMesh();
        meshRenderer.material = roadMaterial;

        for (int i = 0; i < track.Count; i += 8)
        {
            GameObject line = CreateCube(
                "Ligne centrale",
                track.GetPoint(i) + Vector3.up * 0.06f,
                new Vector3(0.18f, 0.03f, 2.2f),
                lineMaterial,
                null);
            line.transform.rotation = Quaternion.LookRotation(track.GetDirection(i), Vector3.up);
        }

        for (int i = 0; i < track.Count; i += 12)
        {
            Vector3 side = track.GetSide(i);
            for (int sign = -1; sign <= 1; sign += 2)
            {
                Vector3 position = track.GetPoint(i) +
                    side * (roadWidth * 0.5f + 0.35f) * sign +
                    Vector3.up * 0.45f;
                Material material = (i / 12) % 2 == 0 ? whiteMaterial : redMaterial;
                CreateCube("Borne", position, new Vector3(0.22f, 0.9f, 0.22f), material, null);
            }
        }

        Vector3 startSide = track.GetSide(0);
        Vector3 direction = track.GetDirection(0);
        for (int i = 0; i < 10; i++)
        {
            float offset = (i - 4.5f) * (roadWidth / 10f);
            Vector3 position = track.GetPoint(0) + startSide * offset + Vector3.up * 0.07f;
            Material material = i % 2 == 0 ? whiteMaterial : darkMaterial;
            GameObject square = CreateCube(
                "Ligne de depart",
                position,
                new Vector3(roadWidth / 10f, 0.04f, 1f),
                material,
                null);
            square.transform.rotation = Quaternion.LookRotation(direction, Vector3.up);
        }
    }

    private void CreateScenery()
    {
        System.Random random = new System.Random(19);
        int created = 0;

        for (int attempt = 0; attempt < 200 && created < 35; attempt++)
        {
            float x = (float)(random.NextDouble() * 180.0 - 70.0);
            float z = (float)(random.NextDouble() * 180.0 - 70.0);
            Vector3 position = new Vector3(x, 0f, z);

            int nearest;
            track.NearestPoint(position, out nearest);
            if ((track.GetPoint(nearest) - position).sqrMagnitude < 144f)
            {
                continue;
            }

            float height = 2.5f + (float)random.NextDouble() * 2f;
            CreateCylinder(
                "Tronc",
                position + Vector3.up * height * 0.35f,
                new Vector3(0.35f, height * 0.7f, 0.35f),
                trunkMaterial,
                null);
            CreateSphere(
                "Feuillage",
                position + Vector3.up * height * 0.9f,
                new Vector3(2.4f, 2.8f, 2.4f),
                leavesMaterial,
                null);
            created++;
        }
    }

    private void CreateCheckpoints()
    {
        float[] fractions = { 0.25f, 0.5f, 0.75f, 1.0f };
        checkpointIndices = new int[fractions.Length];
        checkpointRenderers = new MeshRenderer[fractions.Length];

        for (int i = 0; i < fractions.Length; i++)
        {
            int index = (int)Mathf.Round(track.Count * fractions[i]) % track.Count;
            checkpointIndices[i] = index;

            GameObject gate = CreateCube(
                "Checkpoint " + (i + 1),
                track.GetPoint(index) + Vector3.up * 2.4f,
                new Vector3(roadWidth, 0.25f, 0.35f),
                CreateMaterial(Color.yellow),
                null);
            gate.transform.rotation = Quaternion.LookRotation(track.GetDirection(index), Vector3.up);
            checkpointRenderers[i] = gate.GetComponent<MeshRenderer>();
        }
    }

    private void CreateCar()
    {
        startPosition = track.GetPoint(0);
        startDirection = track.GetDirection(0);

        GameObject carObject = new GameObject("Voiture");
        carObject.transform.position = startPosition + Vector3.up * 0.55f;
        carObject.transform.rotation = Quaternion.LookRotation(startDirection, Vector3.up);

        CreateCube("Carrosserie", new Vector3(0f, 0.25f, 0f), new Vector3(1.9f, 0.65f, 4f), redMaterial, carObject.transform);
        CreateCube("Habitacle", new Vector3(0f, 0.85f, -0.25f), new Vector3(1.55f, 0.55f, 1.8f), darkMaterial, carObject.transform);
        CreateCube("Pare-chocs", new Vector3(0f, 0.15f, 2.05f), new Vector3(2f, 0.25f, 0.25f), whiteMaterial, carObject.transform);

        Vector3[] wheelPositions =
        {
            new Vector3(-1f, -0.2f, 1.25f),
            new Vector3(1f, -0.2f, 1.25f),
            new Vector3(-1f, -0.2f, -1.25f),
            new Vector3(1f, -0.2f, -1.25f)
        };

        for (int i = 0; i < wheelPositions.Length; i++)
        {
            GameObject wheel = CreateCylinder(
                "Roue",
                wheelPositions[i],
                new Vector3(0.8f, 0.35f, 0.8f),
                darkMaterial,
                carObject.transform);
            wheel.transform.localRotation = Quaternion.Euler(0f, 0f, 90f);
        }

        car = carObject.AddComponent<CarController>();
        car.Controls = controls;
        car.ResetAt(startPosition, startDirection);
    }

    private void CreateCamera()
    {
        GameObject cameraObject = new GameObject("Camera de poursuite");
        followCamera = cameraObject.AddComponent<Camera>();
        followCamera.clearFlags = CameraClearFlags.SolidColor;
        followCamera.backgroundColor = new Color(0.45f, 0.7f, 0.95f);
        followCamera.fieldOfView = 60f;
        followCamera.transform.position = car.transform.position - car.Forward * 8f + Vector3.up * 4f;
        followCamera.transform.LookAt(car.transform.position + car.Forward * 3f);
    }

    private void UpdateCheckpoints()
    {
        if (nextCheckpoint >= checkpointIndices.Length)
        {
            return;
        }

        Vector3 target = track.GetPoint(checkpointIndices[nextCheckpoint]);
        if ((car.transform.position - target).sqrMagnitude > 64f)
        {
            return;
        }

        checkpointRenderers[nextCheckpoint].material.color = new Color(0.35f, 0.35f, 0.35f);
        nextCheckpoint++;

        if (nextCheckpoint == checkpointIndices.Length)
        {
            lapCompleted = true;
            car.ControlsEnabled = false;
        }
        else
        {
            checkpointRenderers[nextCheckpoint].material.color = Color.green;
        }
    }

    private void UpdateOffTrack()
    {
        int nearest;
        track.NearestPoint(car.transform.position, out nearest);
        float distance = Mathf.Sqrt((track.GetPoint(nearest) - car.transform.position).sqrMagnitude);

        if (distance > roadWidth * 0.5f + 2.5f)
        {
            offTrackTime += Time.deltaTime;
        }
        else
        {
            offTrackTime = 0f;
        }

        if (offTrackTime > 2f)
        {
            car.ResetAt(track.GetPoint(nearest), track.GetDirection(nearest));
            offTrackTime = 0f;
        }
    }

    private void UpdateCamera()
    {
        Vector3 desired = car.transform.position - car.Forward * 8f + Vector3.up * 4f;
        float smoothing = 1f - Mathf.Exp(-5f * Time.deltaTime);
        followCamera.transform.position = Vector3.Lerp(followCamera.transform.position, desired, smoothing);
        followCamera.transform.LookAt(car.transform.position + car.Forward * 3f + Vector3.up * 0.5f);
    }

    private void Restart()
    {
        elapsed = 0f;
        nextCheckpoint = 0;
        lapCompleted = false;
        offTrackTime = 0f;
        car.ControlsEnabled = true;
        car.ResetAt(startPosition, startDirection);

        for (int i = 0; i < checkpointRenderers.Length; i++)
        {
            checkpointRenderers[i].material.color = Color.yellow;
        }

        checkpointRenderers[0].material.color = Color.green;
        followCamera.transform.position = car.transform.position - car.Forward * 8f + Vector3.up * 4f;
        followCamera.transform.LookAt(car.transform.position + car.Forward * 3f);
    }

    private static string FormatTime(float seconds)
    {
        int minutes = Mathf.FloorToInt(seconds / 60f);
        int wholeSeconds = Mathf.FloorToInt(seconds % 60f);
        int hundredths = Mathf.FloorToInt((seconds % 1f) * 100f);
        return string.Format("{0:00}:{1:00}:{2:00}", minutes, wholeSeconds, hundredths);
    }

    private static GameObject CreateCube(string name, Vector3 position, Vector3 scale, Material material, Transform parent)
    {
        return CreatePrimitive(PrimitiveType.Cube, name, position, scale, material, parent);
    }

    private static GameObject CreateCylinder(string name, Vector3 position, Vector3 scale, Material material, Transform parent)
    {
        return CreatePrimitive(PrimitiveType.Cylinder, name, position, scale, material, parent);
    }

    private static GameObject CreateSphere(string name, Vector3 position, Vector3 scale, Material material, Transform parent)
    {
        return CreatePrimitive(PrimitiveType.Sphere, name, position, scale, material, parent);
    }

    private static GameObject CreatePrimitive(PrimitiveType type, string name, Vector3 position, Vector3 scale, Material material, Transform parent)
    {
        GameObject primitive = GameObject.CreatePrimitive(type);
        primitive.name = name;

        Transform objectTransform = primitive.transform;
        if (parent != null)
        {
            objectTransform.SetParent(parent, false);
        }

        objectTransform.localPosition = position;
        objectTransform.localScale = scale;

        MeshRenderer meshRenderer = primitive.GetComponent<MeshRenderer>();
        if (meshRenderer != null)
        {
            meshRenderer.material = material;
        }

        Collider primitiveCollider = primitive.GetComponent<Collider>();
        if (primitiveCollider != null)
        {
            primitiveCollider.enabled = false;
        }

        return primitive;
    }
}
