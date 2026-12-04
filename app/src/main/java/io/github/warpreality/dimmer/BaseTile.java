package io.github.warpreality.dimmer;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Common tile behaviour: label from resources, subtitle with the current strength. */
abstract class BaseTile extends TileService {
    abstract int label();

    abstract void click();

    @Override
    public void onStartListening() { update(); }

    @Override
    public void onClick() {
        click();
        update();
    }

    void update() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean ready = DimService.instance != null;
        boolean on = Dim.on(this);
        String state = on ? getString(R.string.percent, Dim.level(this)) : getString(R.string.state_off);
        t.setLabel(getString(label()));
        t.setSubtitle(state);
        t.setStateDescription(state);
        t.setState(!ready ? Tile.STATE_UNAVAILABLE : on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
