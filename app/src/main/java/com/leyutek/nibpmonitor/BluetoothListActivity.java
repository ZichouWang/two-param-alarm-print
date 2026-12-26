package com.leyutek.nibpmonitor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.DialogInterface;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.leyutek.nibpmonitor.resource.PermissionHelper;
import com.leyutek.nibpmonitor.resource.PermissionKind;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Set;

/**
 * @author SZLY(COPYRIGHT 2018 - 2020 SZLY. All rights reserved.)
 * @abstract 蓝牙扫描和连接
 * @version V1.0.0
 * @date 2020/09/01
 */
public class BluetoothListActivity extends Activity {
    private static final boolean D = true;
    private static final String TAG = "BluetoothChat";
    public static String DEVICE_ADDRESS = "device_address";
    private static final int REQUEST_LOCATION = 1;

    private Button scanButton;

    private BluetoothAdapter mBluetoothAdapter;
    /**
     * 已经配对蓝牙设备
     */
    private ArrayAdapter<String> mPairedDevicesArrayAdapter;
    /**
     * 扫描到的蓝牙设备
     */
    private ArrayAdapter<String> mNewDevicesArrayAdapter;

    /**
     * @method onCreate方法
     * @param savedInstanceState 用户按到home键，退出界面，用户再次打开时使用该参数恢复原来状态
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth_list);

        scanButton = (Button) findViewById(R.id.btn_scan);
        mPairedDevicesArrayAdapter = new ArrayAdapter<>(this, R.layout.device_name);

        mNewDevicesArrayAdapter = new ArrayAdapter<>(this, R.layout.device_name);

        //已配对列表
        ListView pairedListView = (ListView) findViewById(R.id.lv_paired_devices);
        //列表格式
        pairedListView.setAdapter(mPairedDevicesArrayAdapter);
        //按下监听
        pairedListView.setOnItemClickListener(mDeviceClickListener);

        ListView newDevicesListView = (ListView) findViewById(R.id.lv_new_devices);
        newDevicesListView.setAdapter(mNewDevicesArrayAdapter);
        newDevicesListView.setOnItemClickListener(mDeviceClickListener);

        //当找到设备后注册广播
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        this.registerReceiver(mReceiver, filter);

        //当蓝牙扫描结束后注册广播
        filter = new IntentFilter(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        this.registerReceiver(mReceiver, filter);

        filter = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        this.registerReceiver(mReceiver, filter);

        //获取本地蓝牙设备
        mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        //将每个已配对蓝牙显示出来
        Set<BluetoothDevice> pairedDevices = mBluetoothAdapter.getBondedDevices();

        if (pairedDevices.size() > 0) {
            findViewById(R.id.text_paired_devices).setVisibility(View.VISIBLE);

            for (BluetoothDevice device : pairedDevices) {
                mPairedDevicesArrayAdapter.add(device.getName() +
                        "\n" + device.getAddress());
            }
        } else {
            String noDevices = getResources().getText(R.string.none_paired).toString();
            mPairedDevicesArrayAdapter.add(noDevices);
        }

        scanButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doDiscovery();
            }
        });
    }

    /**
     * @method 扫描蓝牙设备
     */
    private void doDiscovery() {
        if (D) {
            Log.d(TAG, "doDiscovery()");
        }
        setTitle(R.string.scanning);
        //使可用蓝牙设备文本框可见
        findViewById(R.id.text_new_devices).setVisibility(View.VISIBLE);

        //已经扫描完成，则停止扫描
        if (mBluetoothAdapter.isDiscovering()) {
            mBluetoothAdapter.cancelDiscovery();
        }
        mNewDevicesArrayAdapter.clear();
        //第3轮：所有权限检查/申请统一走 PermissionHelper（不再散落调用 checkSelfPermission）。
        if (!PermissionHelper.isGranted(this, PermissionKind.BLUETOOTH)) {
            PermissionHelper.request(this, PermissionKind.BLUETOOTH, REQUEST_LOCATION);
            return;
        }
        mBluetoothAdapter.startDiscovery();
    }

    /**
     * @method 请求蓝牙权限界面关闭后
     * @param requestCode 标识请求的来源
     * @param permissions 具体权限
     * @param grantResults 授权结果
     */
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION) return;
        if (PermissionHelper.isGranted(this, PermissionKind.BLUETOOTH)) {
            //权限统一入口返回后，再开始扫描蓝牙设备。
            mBluetoothAdapter.startDiscovery();
        } else {
            Toast.makeText(getApplicationContext(), "蓝牙权限申请失败，无法搜索设备", Toast.LENGTH_SHORT).show();
            // Permanent denial: guide the user to the system app settings. The
            // Resource Center has the same guidance for its own request path.
            if (!PermissionHelper.shouldShowRationale(this, PermissionKind.BLUETOOTH)) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.ui_permission_required_title)
                        .setMessage(R.string.ui_permission_settings_guide)
                        .setNegativeButton(R.string.ui_action_not_now, null)
                        .setPositiveButton(R.string.ui_action_go_settings, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dialog, int which) {
                                PermissionHelper.openAppSettings(BluetoothListActivity.this);
                            }
                        }).show();
            }
        }
    }
    /**
     * @method 注册广播
     */
    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            BluetoothDevice device;
            //当扫描到可用蓝牙设备
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                //获取可用蓝牙设备
                device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                //若为已配对，则不添加到可用蓝牙设备列表
                if (device.getBondState() != BluetoothDevice.BOND_BONDED) {
                    mNewDevicesArrayAdapter.add(device.getName() + "\n"
                            + device.getAddress());
                }
                //当扫描完成
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                if (mNewDevicesArrayAdapter.getCount() == 0) {
                    String noDevices = getResources().getText(R.string.none_found).toString();
                    //mNewDevicesArrayAdapter.add(noDevices);
                }
            } else if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                //当扫描完成，则停止扫描
                if (mBluetoothAdapter.isDiscovering()) {
                    mBluetoothAdapter.cancelDiscovery();
                }
                device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);

                switch (device.getBondState()) {
                    case BluetoothDevice.BOND_BONDING: //正在配对
                        Toast.makeText(getApplicationContext(),
                                "正在配对 ",
                                Toast.LENGTH_SHORT).show();
                        setTitle(R.string.pairing_device);
                        break;
                    case BluetoothDevice.BOND_BONDED: //配对成功
                        setTitle(R.string.device_already_paired);
                        Toast.makeText(getApplicationContext(),
                                "完成配对 ",
                                Toast.LENGTH_SHORT).show();
                        mNewDevicesArrayAdapter.remove(device.getName() + "\n"
                                + device.getAddress());
                        mPairedDevicesArrayAdapter.add(device.getName() + "\n" +
                                device.getAddress());
                        break;
                    case BluetoothDevice.BOND_NONE:  //取消配对或未配对
                        Toast.makeText(getApplicationContext(),
                                "配对失败或取消 ",
                                Toast.LENGTH_SHORT).show();
                        setTitle(R.string.fail_to_pair);
                        break;
                    default:
                        break;
                }
            }
        }
    };
    /**
     * @method 按下可用蓝牙设备列表中的蓝牙设备后连接蓝牙设备
     */
    private AdapterView.OnItemClickListener mDeviceClickListener
            = new AdapterView.OnItemClickListener() {
        //选项点击事件
        @Override
        public void onItemClick(AdapterView<?> av, View v, int arg2, long arg3) {
            //停止扫描蓝牙设备
            mBluetoothAdapter.cancelDiscovery();
            //获取MAC地址
            String info = ((TextView) v).getText().toString();
            String address = info.substring(info.length() - 17);

            Log.e(TAG, "address" + address);
            //根据地址获取蓝牙设备
            BluetoothDevice device = mBluetoothAdapter.getRemoteDevice(address);
            //作为客户端连接蓝牙设备
            if (device.getBondState() == BluetoothDevice.BOND_BONDED) {
                Intent intent = new Intent();
                intent.putExtra(DEVICE_ADDRESS, address);

                setResult(Activity.RESULT_OK, intent);
                finish();
            } else {
                try {
                    Method createBond = BluetoothDevice.class.getMethod("createBond");
                    createBond.invoke(device);
                } catch (NoSuchMethodException | IllegalAccessException
                        | InvocationTargetException e) {
                    e.printStackTrace();
                }
            }

        }
    };

    /**
     * @method 关闭BluetoothListAcitity触发
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        this.unregisterReceiver(mReceiver);
    }

}
