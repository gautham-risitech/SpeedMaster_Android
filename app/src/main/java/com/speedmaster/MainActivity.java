package com.speedmaster;

import android.content.*;
import android.hardware.usb.UsbManager;
import android.os.Bundle;
import android.view.WindowManager;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.speedmaster.service.UsbSerialManager;
import com.speedmaster.ui.MainViewModel;

public class MainActivity extends AppCompatActivity {

    private MainViewModel mainVm;

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context ctx, Intent intent) {
            if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(intent.getAction()))
                UsbSerialManager.getInstance(getApplicationContext()).connect();
            else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(intent.getAction()))
                UsbSerialManager.getInstance(getApplicationContext()).disconnect();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Keep screen on — tablet is on the floor during drills
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        mainVm = new ViewModelProvider(this).get(MainViewModel.class);

        IntentFilter filter = new IntentFilter();
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        registerReceiver(usbReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(usbReceiver);
        UsbSerialManager.getInstance(getApplicationContext()).disconnect();
    }
}
