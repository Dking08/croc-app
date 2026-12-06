This is a fork of https://github.com/9fans/go/tree/main/plan9/srv9p/example/netshell
with one change: it's `package plan9netshell` instead of `package main`.

It also has:

* [sshd](sshd/), a small SSH server for Plan 9 with exec (with exit statuses),
  PTY shells (using plan9netshell), sftp, and TCP forwarding.
* [plan9exit](plan9exit/), which maps Plan 9's string exit statuses to numeric
  exit codes.
