using System.Collections.Generic;
using UnityEngine;

public sealed class TrackPath
{
    private readonly List<Vector3> controlPoints;
    private readonly List<Vector3> samples = new List<Vector3>();

    public float RoadWidth { get; private set; }
    public int Count { get { return samples.Count; } }

    public TrackPath(IList<Vector3> points, float roadWidth, int samplesPerSegment)
    {
        controlPoints = new List<Vector3>(points);
        RoadWidth = roadWidth;
        int count = controlPoints.Count;

        for (int i = 0; i < count; i++)
        {
            Vector3 p0 = controlPoints[(i - 1 + count) % count];
            Vector3 p1 = controlPoints[i];
            Vector3 p2 = controlPoints[(i + 1) % count];
            Vector3 p3 = controlPoints[(i + 2) % count];

            for (int j = 0; j < samplesPerSegment; j++)
            {
                float t = (float)j / samplesPerSegment;
                samples.Add(CatmullRom(p0, p1, p2, p3, t));
            }
        }
    }

    public Vector3 GetPoint(int index)
    {
        return samples[(index % Count + Count) % Count];
    }

    public Vector3 GetDirection(int index)
    {
        Vector3 direction = GetPoint(index + 1) - GetPoint(index - 1);
        direction.y = 0f;
        return direction.normalized;
    }

    public Vector3 GetSide(int index)
    {
        return Vector3.Cross(Vector3.up, GetDirection(index)).normalized;
    }

    public void NearestPoint(Vector3 position, out int index)
    {
        float best = float.MaxValue;
        index = 0;

        for (int i = 0; i < Count; i++)
        {
            float distance = (samples[i] - position).sqrMagnitude;
            if (distance < best)
            {
                best = distance;
                index = i;
            }
        }
    }

    public Mesh CreateRoadMesh()
    {
        List<Vector3> vertices = new List<Vector3>(Count * 2);
        List<Vector2> uv = new List<Vector2>(Count * 2);
        List<int> triangles = new List<int>(Count * 6);

        for (int i = 0; i < Count; i++)
        {
            Vector3 center = GetPoint(i);
            center.y = 0.03f;
            Vector3 side = GetSide(i) * RoadWidth * 0.5f;
            vertices.Add(center - side);
            vertices.Add(center + side);

            float v = i / 8f;
            uv.Add(new Vector2(0f, v));
            uv.Add(new Vector2(1f, v));
        }

        for (int i = 0; i < Count; i++)
        {
            int next = (i + 1) % Count;
            int a = i * 2;
            int b = a + 1;
            int c = next * 2;
            int d = c + 1;

            triangles.Add(a);
            triangles.Add(c);
            triangles.Add(b);
            triangles.Add(b);
            triangles.Add(c);
            triangles.Add(d);
        }

        Mesh mesh = new Mesh();
        mesh.name = "RouteMesh";
        mesh.SetVertices(vertices);
        mesh.SetUVs(0, uv);
        mesh.SetTriangles(triangles, 0);
        mesh.RecalculateNormals();
        mesh.RecalculateBounds();
        return mesh;
    }

    private static Vector3 CatmullRom(Vector3 p0, Vector3 p1, Vector3 p2, Vector3 p3, float t)
    {
        float t2 = t * t;
        float t3 = t2 * t;

        return 0.5f * (
            2f * p1 +
            (-p0 + p2) * t +
            (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
            (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
    }
}
