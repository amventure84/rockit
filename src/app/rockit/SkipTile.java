package app.rockit;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public final class SkipTile extends TileService {
    @Override public void onStartListening() { refresh(); }

    @Override public void onClick() {
        Settings s = Settings.of(this);
        s.setEnabled(Status.of(this) == Status.NOT_STARTED || !s.enabled());
        SkipService.sync(this);
        refresh();
    }

    private void refresh() {
        Tile t = getQsTile();
        if (t == null) return;
        Status s = Status.of(this);
        t.setState(s == Status.OFF || s == Status.NOT_STARTED ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
        t.setSubtitle(s.title);
        t.updateTile();
    }
}
