package com.newcityrp.launcher;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;

import com.bytedance.shadowhook.ShadowHook;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.joom.paranoid.Obfuscate;
import com.wardrumstudios.utils.WarMedia;

import com.nvidia.devtech.NvAPKFileHelper;

import android.content.res.AssetManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Obfuscate
public class GTASA extends WarMedia implements CustomKeyboard.InputListener {
    // public static GTASA gtasaSelf = null;
    static String vmVersion;

    private static GTASA instance;
    private boolean once = false;

    private LoadingScreen mLoadingScreen;
    private CustomKeyboard mKeyboard;

    private DialogManager mDialog;

    public static GTASA getInstance() {
        return instance;
    }

    // Ensure specific data files that are parsed via CFileMgr::ReadLine are present
    private void ensureDataFiles() {
        File base = getExternalFilesDir(null);
        if (base == null) return;

        // Mirror the assets subpath under ExternalFilesDir
        File dataDir = new File(base, "data");
        if (!dataDir.exists()) dataDir.mkdirs();

        // Backtrace shows CWidgetListShop::LoadFromFile -> ShopUVs.dat
        copyAssetTo("data/ShopUVs.dat", new File(dataDir, "ShopUVs.dat"));

        // Optionally stage other small configs commonly parsed line-by-line
        copyAssetTo("data/fonts.dat", new File(dataDir, "fonts.dat"));
        // Touch configs are lightweight; safe to copy proactively
        copyAssetTo("data/TouchDefaultPhone3x2.cfg", new File(dataDir, "TouchDefaultPhone3x2.cfg"));
        copyAssetTo("data/TouchDefaultPhoneWidescreen.cfg", new File(dataDir, "TouchDefaultPhoneWidescreen.cfg"));
        copyAssetTo("data/TouchDefaultPhoneWidescreen2.cfg", new File(dataDir, "TouchDefaultPhoneWidescreen2.cfg"));
        copyAssetTo("data/TouchDefaultTablet4x3.cfg", new File(dataDir, "TouchDefaultTablet4x3.cfg"));
        copyAssetTo("data/TouchDefaultTabletWidescreen.cfg", new File(dataDir, "TouchDefaultTabletWidescreen.cfg"));
    }

    static {
        ShadowHook.init(new ShadowHook.ConfigBuilder()
                .setMode(ShadowHook.Mode.UNIQUE)
                .build());

        vmVersion = null;
        System.out.println("**** Loading SO's");
        try {
            vmVersion = System.getProperty("java.vm.version");
            System.out.println("vmVersion " + vmVersion);
            System.loadLibrary("ImmEmulatorJ");
        }
        catch (ExceptionInInitializerError | UnsatisfiedLinkError ignored) {
        }
        System.loadLibrary("GTASA");
        try {
            System.loadLibrary("bass");
        } catch (UnsatisfiedLinkError e) {
            Log.e("GTASA", "Failed to load lib 'bass': " + e.getMessage());
        }
        try {
            System.loadLibrary("samp");
        } catch (UnsatisfiedLinkError e) {
            Log.e("GTASA", "Failed to load lib 'samp': " + e.getMessage());
        }
    }

    public static void staticEnterSocialClub()
    {
        //  gtasaSelf.EnterSocialClub();
    }

    public static void staticExitSocialClub() {
        //gtasaSelf.ExitSocialClub();
    }

    public void AfterDownloadFunction() {

    }

    public void EnterSocialClub() {

    }

    private void showLoadingScreen()
    {

    }

    public native void nativeOnPause();
    public native void nativeOnResume();

    private native void onInputEnd(byte[] str);
    @Override
    public void OnInputEnd(String str)
    {
        byte[] toReturn = null;
        try
        {
            toReturn = str.getBytes("windows-1251");
        }
        catch(UnsupportedEncodingException e)
        {

        }

        try {
            onInputEnd(toReturn);
        }
        catch (UnsatisfiedLinkError e5) {
            Log.e("GTASA", e5.getMessage());
        }
    }

    public void setPauseState(boolean pause) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (pause) {
                    mDialog.hideWithoutReset();
//                    mAttachEdit.hideWithoutReset();
                }
                else {
                    if(mDialog.isShow)
                        mDialog.showWithOldContent();
//                    if(mAttachEdit.isShow)
//                        mAttachEdit.showWithoutReset();
                }
            }
        });
    }

    public void exitGame(){
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(false);

        finishAndRemoveTask();
        System.exit(0);
    }

    private void showEditObject()
    {
//        runOnUiThread(new Runnable() {
//            @Override
//            public void run() {
//                mAttachEdit.show();
//            }
//        });
    }

    private void hideEditObject()
    {
//        runOnUiThread(new Runnable() {
//            @Override
//            public void run() {
//                mAttachEdit.hide();
//            }
//        });
    }

    public void showDialog(int dialogId, int dialogTypeId, byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        final String caption = new String(bArr, StandardCharsets.UTF_8);
        final String content = new String(bArr2, StandardCharsets.UTF_8);
        final String leftBtnText = new String(bArr3, StandardCharsets.UTF_8);
        final String rightBtnText = new String(bArr4, StandardCharsets.UTF_8);
        runOnUiThread(() -> { this.mDialog.show(dialogId, dialogTypeId, caption, content, leftBtnText, rightBtnText); });
    }

    private void hideLoadingScreen()
    {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                mLoadingScreen.hide();
            }
        });
    }

    private void showTab()
    {

    }

    private void hideTab()
    {

    }

    private void setTab(int id, String name, int score, int ping)
    {

    }

    private void clearTab()
    {

    }

    private void showKeyboard()
    {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Log.d("AXL", "showKeyboard()");
                mKeyboard.ShowInputLayout();
            }
        });
    }

    private void hideKeyboard()
    {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                mKeyboard.HideInputLayout();
            }
        });
    }

    public void ExitSocialClub() {

    }

    public boolean ServiceAppCommand(String str, String str2)
    {
        return false;
    }

    public int ServiceAppCommandValue(String str, String str2)
    {
        return 0;
    }

    public native void main();

    public void onActivityResult(int i, int i2, Intent intent)
    {
        super.onActivityResult(i, i2, intent);
    }

    public void onConfigurationChanged(Configuration configuration)
    {
        super.onConfigurationChanged(configuration);
    }

    public void onCreate(Bundle bundle)
    {
        if(!once)
        {
            once = true;
        }

        // Call super first to ensure Activity/Window are properly initialized before native init
        super.onCreate(bundle);

        //if(!SignatureChecker.isSignatureValid(this, getPackageName()))
        //{
        //Toast.makeText(this, "Use original launcher! No remake", Toast.LENGTH_LONG).show();
        //return;
        //}

        mKeyboard = new CustomKeyboard(this);

        mDialog = new DialogManager(this);

        instance = this;
        
        mLoadingScreen = new LoadingScreen(this);


        System.out.println("GTASA onCreate");
        //  gtasaSelf = this;
        //  wantsAccelerometer = true;

        // Ensure NvAPKFileHelper has a valid Context for assets access
        try {
            NvAPKFileHelper.getInstance().setContext(this);
        } catch (Throwable t) {
            Log.e("GTASA", "NvAPKFileHelper setContext failed: " + t.getMessage());
        }

        // Proactively copy required scache files from assets to external files dir if missing
        copyAssetIfMissing("scache.txt");
        copyAssetIfMissing("scache_small.txt");
        copyAssetIfMissing("scache_small_low.txt");

        // Ensure default settings.ini and fonts exist where native expects them
        ensureFontsAndSettings();

        // Ensure language text files (GXT) are present for CText::Load
        ensureTextLanguageFiles();

        // Ensure critical data files needed by native (e.g., ShopUVs.dat)
        ensureDataFiles();

        try {
            initializeSAMP();
        } catch (UnsatisfiedLinkError e5) {
            Log.e("GTASA", e5.getMessage());
        }
    }

    public native void onEventBackPressed();

    private native void initializeSAMP();

    public void onDestroy()
    {
        System.out.println("GTASA onDestroy");
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        onEventBackPressed();
    }

    public boolean onKeyDown(int i, KeyEvent keyEvent)
    {
        if(i == KeyEvent.KEYCODE_BACK)
        {
            onEventBackPressed();
        }
        return super.onKeyDown(i, keyEvent);
    }

    public void onPause()
    {
        System.out.println("GTASA onPause");
        super.onPause();
        nativeOnPause();
        // NOTE: Previously we force-killed the process here, which caused immediate app exit
        // and looked like a crash. Keep the process alive to allow proper resume/debugging.
    }

    public void onRestart()
    {
        System.out.println("GTASA onRestart");
        super.onRestart();
    }

    public void onResume()
    {
        System.out.println("GTASA onResume");
        super.onResume();
        nativeOnResume();
    }

    public void onStart()
    {
        System.out.println("GTASA onStart");
        super.onStart();
    }

    public void onStop()
    {
        System.out.println("GTASA onStop");
        super.onStop();
    }

    public native void setCurrentScreenSize(int i, int i2);

    // Helper: copy asset to external files dir if not present
    private void copyAssetIfMissing(String assetName) {
        File outFile = new File(getExternalFilesDir(null), assetName);
        if (outFile.exists()) return;
        // ensure parent dirs
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        AssetManager am = getAssets();
        try (InputStream is = am.open(assetName); FileOutputStream fos = new FileOutputStream(outFile)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) {
                fos.write(buf, 0, r);
            }
            fos.flush();
            Log.i("GTASA", "Copied asset: " + assetName + " -> " + outFile.getAbsolutePath());
        } catch (IOException e) {
            Log.w("GTASA", "Failed copying asset " + assetName + ": " + e.getMessage());
        }
    }

    // Helper: copy asset (with subpath) to a specific output file path
    private void copyAssetTo(String assetPath, File outFile) {
        if (outFile.exists()) return;
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        AssetManager am = getAssets();
        try (InputStream is = am.open(assetPath); FileOutputStream fos = new FileOutputStream(outFile)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) {
                fos.write(buf, 0, r);
            }
            fos.flush();
            Log.i("GTASA", "Copied asset: " + assetPath + " -> " + outFile.getAbsolutePath());
        } catch (IOException e) {
            Log.w("GTASA", "Failed copying asset " + assetPath + ": " + e.getMessage());
        }
    }

    // Ensure settings.ini and required fonts are present under ExternalFilesDir/SAMP
    private void ensureFontsAndSettings() {
        File base = getExternalFilesDir(null);
        if (base == null) return;

        // Copy settings.ini to SAMP/settings.ini if missing
        File sampDir = new File(base, "SAMP");
        if (!sampDir.exists()) sampDir.mkdirs();
        File settingsOut = new File(sampDir, "settings.ini");
        copyAssetTo("settings.ini", settingsOut);

        // Prepare fonts directory
        File fontsDir = new File(sampDir, "fonts");
        if (!fontsDir.exists()) fontsDir.mkdirs();

        // Native UI expects arial_bold.ttf (see FONT_NAME in native)
        File arialBoldOut = new File(fontsDir, "arial_bold.ttf");
        // Use an available font as the source (closest to Arial Bold)
        copyAssetTo("Fonts/HELVETICANEUELTCOM-MD.TTF", arialBoldOut);

        // Settings may reference Arial.ttf (variasi kapitalisasi). Provide both.
        File arialCapOut = new File(fontsDir, "Arial.ttf");
        File arialLowOut = new File(fontsDir, "arial.ttf");
        copyAssetTo("Fonts/HELVETICANEUELTCOM-MD.TTF", arialCapOut);
        copyAssetTo("Fonts/HELVETICANEUELTCOM-MD.TTF", arialLowOut);
    }

    // Ensure Text/*.gxt copied to ExternalFilesDir/TEXT and Text so native can load language files
    private void ensureTextLanguageFiles() {
        File base = getExternalFilesDir(null);
        if (base == null) return;

        // Create both uppercase and lowercase directories to be safe with path expectations
        File textUpperDir = new File(base, "TEXT");
        File textLowerDir = new File(base, "Text");
        if (!textUpperDir.exists()) textUpperDir.mkdirs();
        if (!textLowerDir.exists()) textLowerDir.mkdirs();

        String[] gxtFiles = new String[] {
                "american.gxt",
                "french.gxt",
                "german.gxt",
                "italian.gxt",
                "japanese.gxt",
                "russian.gxt",
                "spanish.gxt"
        };

        for (String name : gxtFiles) {
            // Source paths in assets use 'Text/' based on assetfile.txt
            String assetPath = "Text/" + name;
            // Copy to TEXT/ and Text/
            copyAssetTo(assetPath, new File(textUpperDir, name));
            copyAssetTo(assetPath, new File(textLowerDir, name));
        }
    }
}