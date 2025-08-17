package com.newcityrp.launcher;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.widget.Toast;

import com.bytedance.shadowhook.ShadowHook;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.joom.paranoid.Obfuscate;
import com.wardrumstudios.utils.WarMedia;

import com.newcityrp.launcher.LoadingScreen;
import com.newcityrp.launcher.CustomKeyboard;

import java.io.UnsupportedEncodingException;

@Obfuscate
public class GTASA extends WarMedia implements CustomKeyboard.InputListener {
    // public static GTASA gtasaSelf = null;
    static String vmVersion;

    private static GTASA instance;
    private boolean once = false;

    private LoadingScreen mLoadingScreen;
    private CustomKeyboard mKeyboard;

    public static GTASA getInstance() {
        return instance;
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
        System.loadLibrary("bass");
        System.loadLibrary("samp");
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
//                if (pause) {
//                    mDialog.hideWithoutReset();
//                    mAttachEdit.hideWithoutReset();
//                }
//                else {
//                    if(mDialog.isShow)
//                        mDialog.showWithOldContent();
//                    if(mAttachEdit.isShow)
//                        mAttachEdit.showWithoutReset();
//                }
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
//        final String caption = new String(bArr, StandardCharsets.UTF_8);
//        final String content = new String(bArr2, StandardCharsets.UTF_8);
//        final String leftBtnText = new String(bArr3, StandardCharsets.UTF_8);
//        final String rightBtnText = new String(bArr4, StandardCharsets.UTF_8);
//        runOnUiThread(() -> { this.mDialog.show(dialogId, dialogTypeId, caption, content, leftBtnText, rightBtnText); });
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

        //if(!SignatureChecker.isSignatureValid(this, getPackageName()))
        //{
        //Toast.makeText(this, "Use original launcher! No remake", Toast.LENGTH_LONG).show();
        //return;
        //}

        mKeyboard = new CustomKeyboard(this);

        instance = this;
        
        mLoadingScreen = new LoadingScreen(this);


        System.out.println("GTASA onCreate");
        //  gtasaSelf = this;
        //  wantsAccelerometer = true;

        try {
            initializeSAMP();
        } catch (UnsatisfiedLinkError e5) {
            Log.e("GTASA", e5.getMessage());
        }

        super.onCreate(bundle);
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

        // Finish this activity and kill the entire process:
        finishAffinity();  // finishes this activity and all parents
        android.os.Process.killProcess(android.os.Process.myPid());
        System.exit(0);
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
}