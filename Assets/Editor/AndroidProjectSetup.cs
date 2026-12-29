#if UNITY_EDITOR
using UnityEditor;

public static class AndroidProjectSetup
{
    [InitializeOnLoadMethod]
    private static void ConfigureAndroidPlayer()
    {
        PlayerSettings.companyName = "romainplot19-bot";
        PlayerSettings.productName = "Rallye 3D";
        PlayerSettings.applicationIdentifier = "com.romainplot19.rallye3d";
        PlayerSettings.SetScriptingBackend(BuildTarget.Android, ScriptingImplementation.Mono2x);
    }
}
#endif
