package com.ahmed.lightswitch;

import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Quick Settings tile: swipe down the notification shade and tap "Room light"
 * to toggle the light without opening the app.
 */
public class LightTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        LightApi.send(this, "/status", (ok, on, timer) -> update(ok, on));
    }

    @Override
    public void onClick() {
        super.onClick();
        Tile t = getQsTile();
        if (t != null) {
            setSubtitle(t, "...");
            t.updateTile();
        }
        LightApi.send(this, "/toggle", (ok, on, timer) -> update(ok, on));
    }

    private void update(boolean ok, boolean on) {
        Tile t = getQsTile();
        if (t == null) return;
        if (!ok) {
            t.setState(Tile.STATE_UNAVAILABLE);
            setSubtitle(t, getString(R.string.tile_offline));
        } else {
            t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            setSubtitle(t, getString(on ? R.string.tile_on : R.string.tile_off));
        }
        t.updateTile();
    }

    private static void setSubtitle(Tile t, String s) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) t.setSubtitle(s);
    }
}
