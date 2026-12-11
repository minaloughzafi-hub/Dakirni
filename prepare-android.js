// يجهّز مشروع أندرويد: ملفات الويب + الكود الأصلي (Java) + الصلاحيات
const fs = require('fs');
const path = require('path');
const cp = require('child_process');

fs.mkdirSync('www', { recursive: true });
for (const f of ['index.html', 'manifest.json', 'icon.png']) {
  fs.copyFileSync(f, path.join('www', f));
}
if (!fs.existsSync('android')) cp.execSync('npx cap add android', { stdio: 'inherit' });

// ملفات Java
const javaDir = 'android/app/src/main/java/com/zikr/reminder';
fs.mkdirSync(javaDir, { recursive: true });
for (const f of ['MainActivity.java', 'ZikrService.java', 'ZikrPlugin.java', 'BootReceiver.java', 'DoneReceiver.java']) {
  fs.copyFileSync(f, path.join(javaDir, f));
}

// أيقونة الإشعار الصغيرة
const dr = 'android/app/src/main/res/drawable';
fs.mkdirSync(dr, { recursive: true });
fs.writeFileSync(path.join(dr, 'ic_stat_zikr.xml'),
`<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
  <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="M12,2a10,10 0 1,0 0,20a10,10 0 1,0 0,-20zM12,6a6,6 0 1,1 0,12a6,6 0 1,1 0,-12z"/>
</vector>`);

// AndroidManifest
const mf = 'android/app/src/main/AndroidManifest.xml';
let xml = fs.readFileSync(mf, 'utf8');
const perms = [
  'android.permission.POST_NOTIFICATIONS',
  'android.permission.FOREGROUND_SERVICE',
  'android.permission.FOREGROUND_SERVICE_SPECIAL_USE',
  'android.permission.RECEIVE_BOOT_COMPLETED'
];
for (const p of perms) {
  const tag = `<uses-permission android:name="${p}" />`;
  if (!xml.includes(p)) xml = xml.replace('<application', tag + '\n    <application');
}
if (!xml.includes('ZikrService')) {
  xml = xml.replace('</application>', `
        <service android:name="com.zikr.reminder.ZikrService" android:exported="false" android:foregroundServiceType="specialUse">
            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="periodic dhikr reminders while the screen is on" />
        </service>
        <receiver android:name="com.zikr.reminder.BootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
            </intent-filter>
        </receiver>
        <receiver android:name="com.zikr.reminder.DoneReceiver" android:exported="false" />
    </application>`);
}
if (!xml.includes('supportsRtl')) xml = xml.replace('<application', '<application android:supportsRtl="true"');
fs.writeFileSync(mf, xml);
console.log('Android project ready');
