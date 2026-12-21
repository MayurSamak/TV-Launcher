package com.mytvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** TV power-on: when Android finishes booting (and on quick-boot /
 *  app update), open the launcher. The real guarantee is being the
 *  DEFAULT HOME app (Settings > Set as default launcher, ROLE_HOME):
 *  then Android itself shows this on power-on and Home button.
 *  This receiver is the backup for TVs that boot to another home.
 *  Note: some TVs block background activity starts — then only the
 *  default-HOME setting works, which is why the app asks for it. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String a = intent == null ? "" : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a)
                || "android.intent.action.QUICKBOOT_POWERON".equals(a)
                || "com.htc.intent.action.QUICKBOOT_POWERON".equals(a)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            try {
                Intent home = new Intent(context, AvanHomeActivity.class);
                home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(home);
            } catch (Exception ignore) {
                // TV blocked background start: default-HOME role covers it.
            }
        }
    }
}
