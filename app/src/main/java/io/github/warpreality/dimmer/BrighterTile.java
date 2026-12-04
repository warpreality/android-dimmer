package io.github.warpreality.dimmer;

public class BrighterTile extends BaseTile {
    @Override int label() { return R.string.tile_brighter; }

    @Override void click() { Dim.step(this, -1); }
}
