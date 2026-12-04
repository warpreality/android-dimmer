package io.github.warpreality.dimmer;

public class ToggleTile extends BaseTile {
    @Override int label() { return R.string.tile_toggle; }

    @Override void click() { Dim.setOn(this, !Dim.on(this)); }
}
