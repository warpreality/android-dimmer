package io.github.warpreality.dimmer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Notification buttons. */
public class Receiver extends BroadcastReceiver {
    static final String DARKER = "io.github.warpreality.dimmer.DARKER";
    static final String BRIGHTER = "io.github.warpreality.dimmer.BRIGHTER";
    static final String TOGGLE = "io.github.warpreality.dimmer.TOGGLE";
    static final String POPUP = "io.github.warpreality.dimmer.POPUP";
    static final String REPOST = "io.github.warpreality.dimmer.REPOST";

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (DARKER.equals(a)) Dim.step(c, 1);
        else if (BRIGHTER.equals(a)) Dim.step(c, -1);
        else if (TOGGLE.equals(a)) Dim.setOn(c, !Dim.on(c));
        else if (REPOST.equals(a)) Dim.apply(c);
        else if (POPUP.equals(a) && DimService.instance != null) DimService.instance.showPopup();
    }
}
