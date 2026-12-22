package com.rootlocalghost.tacet.core.shizuku;

interface IShellUserService {
    // Official Shizuku destroy transaction code
    void destroy() = 16777114;

    // Executes argv command in Shizuku privileged process; returns [exitCode, stdout, stderr]
    String[] exec(in String[] command) = 1;
}
