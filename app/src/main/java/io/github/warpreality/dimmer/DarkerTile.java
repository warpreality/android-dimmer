package io.github.warpreality.dimmer;

public class DarkerTile extends BaseTile {
    @Override int label() { return R.string.tile_darker; }

    @Override void click() { Dim.step(this, 1); }
}
