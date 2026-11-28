package com.ahmed.lightswitch;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private TextView status, address;
    private ImageView bulb;
    private Button btnOn, btnOff;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean busy = false;

    private final Runnable poller = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, 5000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        status = findViewById(R.id.status);
        address = findViewById(R.id.address);
        bulb = findViewById(R.id.bulb);
        btnOn = findViewById(R.id.btn_on);
        btnOff = findViewById(R.id.btn_off);

        btnOn.setOnClickListener(v -> command("/on", "Turning on..."));
        btnOff.setOnClickListener(v -> command("/off", "Turning off..."));
        findViewById(R.id.t5).setOnClickListener(v -> command("/timer?min=5", "Timer: 5 min"));
        findViewById(R.id.t15).setOnClickListener(v -> command("/timer?min=15", "Timer: 15 min"));
        findViewById(R.id.t30).setOnClickListener(v -> command("/timer?min=30", "Timer: 30 min"));
        findViewById(R.id.settings).setOnClickListener(v -> askAddress());

        if (LightApi.getAddress(this).isEmpty()) askAddress();
        showAddress();
    }

    @Override protected void onResume() { super.onResume(); handler.post(poller); }
    @Override protected void onPause()  { super.onPause();  handler.removeCallbacks(poller); }

    private void command(String path, String msg) {
        if (busy) return;
        busy = true;
        status.setText(msg);
        setButtons(false);
        LightApi.send(this, path, (ok, on, timer) -> {
            busy = false;
            setButtons(true);
            show(ok, on, timer);
            if (!ok) Toast.makeText(this, R.string.not_reached, Toast.LENGTH_SHORT).show();
        });
    }

    private void refresh() {
        if (busy) return;
        LightApi.send(this, "/status", this::show);
    }

    private void show(boolean ok, boolean on, int timer) {
        if (!ok) {
            status.setText(R.string.not_connected);
            bulb.setAlpha(0.35f);
            bulb.setImageResource(R.drawable.ic_bulb_off_big);
            return;
        }
        bulb.setAlpha(1f);
        bulb.setImageResource(on ? R.drawable.ic_bulb_on_big : R.drawable.ic_bulb_off_big);
        String s = getString(on ? R.string.light_on : R.string.light_off);
        if (timer > 0) s += " · " + getString(R.string.off_in, (timer + 59) / 60);
        status.setText(s);
    }

    private void setButtons(boolean enabled) {
        btnOn.setAlpha(enabled ? 1f : 0.5f);
        btnOff.setAlpha(enabled ? 1f : 0.5f);
    }

    private void showAddress() {
        String a = LightApi.getAddress(this);
        address.setText(a.isEmpty() ? getString(R.string.no_address) : a);
    }

    private void askAddress() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        String current = LightApi.getAddress(this);
        input.setText(current.isEmpty() ? "http://192.168.1.200" : current);
        input.setSelection(input.getText().length());
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, pad / 2);

        new AlertDialog.Builder(this)
                .setTitle(R.string.address_title)
                .setMessage(R.string.address_help)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    LightApi.setAddress(this, input.getText().toString());
                    showAddress();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
