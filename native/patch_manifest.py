import sys
p=sys.argv[1]
s=open(p,encoding="utf-8").read()
f="""
        <intent-filter>
            <action android:name="android.intent.action.VIEW" />
            <category android:name="android.intent.category.DEFAULT" />
            <category android:name="android.intent.category.BROWSABLE" />
            <data android:scheme="geo" />
        </intent-filter>
        <intent-filter>
            <action android:name="android.intent.action.VIEW" />
            <category android:name="android.intent.category.DEFAULT" />
            <category android:name="android.intent.category.BROWSABLE" />
            <data android:scheme="https" />
            <data android:scheme="http" />
            <data android:host="www.google.com" />
            <data android:host="google.com" />
            <data android:host="www.google.it" />
            <data android:host="google.it" />
            <data android:host="goo.gl" />
            <data android:pathPrefix="/maps" />
        </intent-filter>
        <intent-filter>
            <action android:name="android.intent.action.VIEW" />
            <category android:name="android.intent.category.DEFAULT" />
            <category android:name="android.intent.category.BROWSABLE" />
            <data android:scheme="https" />
            <data android:scheme="http" />
            <data android:host="maps.google.com" />
            <data android:host="maps.app.goo.gl" />
        </intent-filter>
        <intent-filter>
            <action android:name="android.intent.action.PROCESS_TEXT" />
            <category android:name="android.intent.category.DEFAULT" />
            <data android:mimeType="text/plain" />
        </intent-filter>
        <intent-filter>
            <action android:name="android.intent.action.SEND" />
            <category android:name="android.intent.category.DEFAULT" />
            <data android:mimeType="text/plain" />
        </intent-filter>
"""
i=s.index("</activity>")
s=s[:i]+f+"    "+s[i:]
j=s.index("</application>")
s=s[:j]+'    <service android:name=".LocService" android:exported="false" android:foregroundServiceType="location" />\n    '+s[j:]
open(p,"w",encoding="utf-8").write(s)
print("manifest ok")
