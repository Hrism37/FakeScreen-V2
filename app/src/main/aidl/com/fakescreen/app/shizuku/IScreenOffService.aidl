package com.fakescreen.app.shizuku;

/**
 * AIDL contract for the Shizuku user service.
 *
 * The implementation runs inside a process started by Shizuku with the shell
 * (uid 2000) identity, which is the only way a normal app can ask the system to
 * press the power key or read/write a system setting without holding the
 * matching signature permission.
 *
 * Deliberately narrow: no arbitrary shell strings cross this boundary. The
 * setting calls accept a namespace from a fixed whitelist and a key/value that
 * is validated with a strict character set inside the service.
 *
 * Transaction id 16777114 is reserved by Shizuku for destroying the service.
 */
interface IScreenOffService {
    void destroy() = 16777114;
    boolean turnScreenOff() = 1;
    int shellUid() = 2;
    String getSetting(String namespace, String key) = 3;
    boolean putSetting(String namespace, String key, String value) = 4;
    String listSettings(String namespace) = 5;
}
