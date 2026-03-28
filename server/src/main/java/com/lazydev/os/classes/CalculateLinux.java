package com.lazydev.os.classes;

import com.lazydev.os.OS;

public class CalculateLinux implements OS {
  private String name = "Calculate";
  private String poweroffCommand = "poweroff";
  private String rebootCommand = "reboot";
  private String updateCommand = buildUpdateCommand();
  private String getApplicationsCommand = buildGetApplicationsCommand();

  @Override
  public String name() {
    return name;
  }

  @Override
  public String poweroffCommand() {
    return poweroffCommand;
  }

  @Override
  public String rebootCommand() {
    return rebootCommand;
  }

  @Override
  public String updateCommand() {
    return updateCommand;
  }

  @Override
  public String getApplicationsCommand() {
    return getApplicationsCommand;
  }

  @Override
  public String autoConfigureVncCommand(String password) {
    return buildX11VncSetupCommand(buildEnsureBinaryInstalledCommand(
        "x11vnc",
        "x11-misc/x11vnc",
        "x11vnc"), password);
  }

  @Override
  public String autoConfigureWakeOnLanCommand() {
    return buildWakeOnLanSetupCommand(buildEnsureBinaryInstalledCommand(
        "ethtool",
        "sys-apps/ethtool",
        "ethtool"));
  }

  private String buildUpdateCommand() {
    return """
        if command -v python3 >/dev/null 2>&1 && python3 -c "import calculate.core.core_main" >/dev/null 2>&1; then
          python3 /usr/bin/cl-update -o OFF -f
        else
          cl-update -o OFF -f
        fi
        """;
  }

  private String buildGetApplicationsCommand() {
    return """
        set -eu
        first=1
        printf '['
        for pkg_dir in /var/db/pkg/*/*; do
          [ -d "$pkg_dir" ] || continue
          name=""
          version=""
          pf="$(basename "$pkg_dir")"
          if [ -f "$pkg_dir/PN" ]; then
            name="$(tr -d '\\n' <"$pkg_dir/PN")"
          fi
          if [ -f "$pkg_dir/PVR" ]; then
            version="$(tr -d '\\n' <"$pkg_dir/PVR")"
          elif [ -f "$pkg_dir/PV" ]; then
            version="$(tr -d '\\n' <"$pkg_dir/PV")"
          fi
          if [ -z "$name" ] || [ -z "$version" ]; then
            case "$pf" in
              *-[0-9]*)
                parsed_name="${pf%%-[0-9]*}"
                parsed_version="${pf#"$parsed_name"-}"
                ;;
              *)
                parsed_name="$pf"
                parsed_version=""
                ;;
            esac
            if [ -z "$name" ]; then
              name="$parsed_name"
            fi
            if [ -z "$version" ]; then
              version="$parsed_version"
            fi
          fi
          if [ "$first" -eq 0 ]; then
            printf ','
          fi
          first=0
          printf '{"name":"%s","version":"%s","installSource":"portage"}' "$name" "$version"
        done
        printf ']'
        """;
  }

  private String buildX11VncSetupCommand(String installCommand, String password) {
    return """
        set -eu
        %s
        X11VNC_BIN="${REMOTE_ADMIN_LAST_INSTALLED_BIN:-}"
        if [ -z "$X11VNC_BIN" ]; then
          X11VNC_BIN="$(command -v x11vnc 2>/dev/null || true)"
        fi
        if [ -z "$X11VNC_BIN" ]; then
          for candidate in /usr/bin/x11vnc /usr/sbin/x11vnc /usr/local/bin/x11vnc /usr/local/sbin/x11vnc /bin/x11vnc /sbin/x11vnc; do
            if [ -x "$candidate" ]; then
              X11VNC_BIN="$candidate"
              break
            fi
          done
        fi
        [ -n "$X11VNC_BIN" ] || {
          echo 'x11vnc binary not found after installation attempt' >&2
          exit 1
        }
        install -d -m 700 /etc/remote-administration
        cat >/etc/remote-administration/x11vnc-launcher.sh <<'EOF'
        #!/bin/sh
        set -eu

        X11VNC_BIN="__X11VNC_BIN__"
        PASSFILE="/etc/remote-administration/x11vnc.pass"

        resolve_x11_session() {
          for env_file in /proc/[0-9]*/environ; do
            [ -r "$env_file" ] || continue
            display="$(tr '\\0' '\\n' <"$env_file" | sed -n 's/^DISPLAY=//p' | head -n 1)"
            case "$display" in
              :[0-9]*)
                ;;
              *)
                continue
                ;;
            esac
            xauthority="$(tr '\\0' '\\n' <"$env_file" | sed -n 's/^XAUTHORITY=//p' | head -n 1)"
            if [ -n "$xauthority" ] && [ -r "$xauthority" ]; then
              printf '%%s|%%s\\n' "$display" "$xauthority"
              return 0
            fi
            pid="${env_file#/proc/}"
            pid="${pid%%/environ}"
            user="$(ps -o user= -p "$pid" 2>/dev/null | awk 'NR == 1 {print $1}')"
            if [ -n "$user" ]; then
              home="$(getent passwd "$user" | cut -d: -f6 2>/dev/null || true)"
              if [ -n "$home" ] && [ -r "$home/.Xauthority" ]; then
                printf '%%s|%%s\\n' "$display" "$home/.Xauthority"
                return 0
              fi
            fi
          done

          for user in $(who | awk '{print $1}' | sort -u); do
            home="$(getent passwd "$user" | cut -d: -f6 2>/dev/null || true)"
            if [ -n "$home" ] && [ -r "$home/.Xauthority" ]; then
              printf ':0|%%s\\n' "$home/.Xauthority"
              return 0
            fi
          done

          return 1
        }

        while :; do
          session="$(resolve_x11_session || true)"
          if [ -n "$session" ]; then
            display="${session%%|*}"
            xauthority="${session#*|}"
            exec "$X11VNC_BIN" \\
              -display "$display" \\
              -auth "$xauthority" \\
              -forever -loop -noxdamage -noshm -repeat -shared \\
              -rfbauth "$PASSFILE" -rfbport 5900
          fi
          sleep 5
        done
        EOF
        escaped_x11vnc_bin="$(printf '%%s\\n' "$X11VNC_BIN" | sed 's/[&|]/\\\\&/g')"
        sed -i "s|__X11VNC_BIN__|$escaped_x11vnc_bin|g" /etc/remote-administration/x11vnc-launcher.sh
        chmod 755 /etc/remote-administration/x11vnc-launcher.sh
        "$X11VNC_BIN" -storepasswd %s /etc/remote-administration/x11vnc.pass >/dev/null
        chmod 600 /etc/remote-administration/x11vnc.pass
        if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then
          install -d -m 755 /etc/systemd/system
          cat >/etc/systemd/system/x11vnc.service <<EOF
        [Unit]
        Description=Auto-configured x11vnc server
        After=graphical.target display-manager.service network.target
        Wants=graphical.target

        [Service]
        Type=simple
        ExecStart=/etc/remote-administration/x11vnc-launcher.sh
        Restart=always
        RestartSec=3

        [Install]
        WantedBy=graphical.target
        EOF
          systemctl daemon-reload
          systemctl enable --now x11vnc.service
          systemctl --no-pager --full status x11vnc.service || true
        elif command -v rc-update >/dev/null 2>&1 && [ -x /sbin/openrc-run ]; then
          cat >/etc/init.d/x11vnc <<EOF
        #!/sbin/openrc-run
        description="Auto-configured x11vnc server"
        command="/etc/remote-administration/x11vnc-launcher.sh"
        command_background=true
        pidfile="/run/x11vnc.pid"

        depend() {
            need net
            use net-online
            after net-online
        }
        EOF
          chmod +x /etc/init.d/x11vnc
          if [ -x /etc/init.d/net-online ]; then
            rc-update add net-online default >/dev/null 2>&1 || true
          fi
          rc-update add x11vnc default >/dev/null 2>&1 || true
          rc-service x11vnc restart >/dev/null 2>&1 || rc-service x11vnc start
          rc-service x11vnc status || true
        else
          echo 'Unsupported init system for automatic x11vnc setup: systemd/openrc not found' >&2
          exit 1
        fi
        printf 'Automatic x11vnc setup finished on port 5900\\n'
        """
        .formatted(installCommand, shellQuote(password));
  }

  private String buildWakeOnLanSetupCommand(String installCommand) {
    return """
        set -eu
        %s
        IFACE="$(ip route show default 2>/dev/null | awk '/default/ {print $5; exit}')"
        if [ -z "$IFACE" ]; then
          IFACE="$(ip -o link show | awk -F': ' '$2 != "lo" {print $2; exit}')"
        fi
        if [ -z "$IFACE" ]; then
          echo 'No suitable network interface found for Wake-on-LAN setup'
          exit 1
        fi
        ETHTOOL_BIN="${REMOTE_ADMIN_LAST_INSTALLED_BIN:-}"
        if [ -z "$ETHTOOL_BIN" ]; then
          ETHTOOL_BIN="$(command -v ethtool 2>/dev/null || true)"
        fi
        if [ -z "$ETHTOOL_BIN" ]; then
          for candidate in /usr/bin/ethtool /usr/sbin/ethtool /usr/local/bin/ethtool /usr/local/sbin/ethtool /bin/ethtool /sbin/ethtool; do
            if [ -x "$candidate" ]; then
              ETHTOOL_BIN="$candidate"
              break
            fi
          done
        fi
        [ -n "$ETHTOOL_BIN" ] || {
          echo 'ethtool binary not found after installation attempt' >&2
          exit 1
        }
        "$ETHTOOL_BIN" -s "$IFACE" wol g
        if command -v systemctl >/dev/null 2>&1 && [ -d /run/systemd/system ]; then
          install -d -m 755 /etc/systemd/system
          cat >/etc/systemd/system/wol-setup.service <<EOF
        [Unit]
        Description=Auto-configured Wake-on-LAN for $IFACE
        After=network-online.target
        Wants=network-online.target

        [Service]
        Type=oneshot
        ExecStart=$ETHTOOL_BIN -s $IFACE wol g
        RemainAfterExit=yes

        [Install]
        WantedBy=multi-user.target
        EOF
          systemctl daemon-reload
          systemctl enable --now wol-setup.service
        elif command -v rc-update >/dev/null 2>&1 && [ -x /sbin/openrc-run ]; then
          cat >/etc/init.d/wol-setup <<EOF
        #!/sbin/openrc-run
        description="Auto-configured Wake-on-LAN for $IFACE"
        command="$ETHTOOL_BIN"
        command_args="-s $IFACE wol g"

        depend() {
            need net
            use net-online
            after net-online
        }
        EOF
          chmod +x /etc/init.d/wol-setup
          if [ -x /etc/init.d/net-online ]; then
            rc-update add net-online default >/dev/null 2>&1 || true
          fi
          rc-update add wol-setup default >/dev/null 2>&1 || true
          rc-service wol-setup restart >/dev/null 2>&1 || rc-service wol-setup start
          rc-service wol-setup status || true
        else
          echo 'Unsupported init system for Wake-on-LAN setup: systemd/openrc not found' >&2
          exit 1
        fi
        printf 'Automatic Wake-on-LAN setup finished on interface %%s\\n' "$IFACE"
        "$ETHTOOL_BIN" "$IFACE" | grep -i 'Wake-on' || true
        printf 'Wake from full power-off still depends on BIOS/UEFI and NIC support.\\n'
        """
        .formatted(installCommand);
  }

  private String buildEnsureBinaryInstalledCommand(
      String binaryName, String packageAtom, String displayName) {
    return """
        REMOTE_ADMIN_PACKAGE_ATOM="%s"
        export REMOTE_ADMIN_PACKAGE_ATOM
        resolve_binary_path() {
          hash -r >/dev/null 2>&1 || true
          resolved="$(command -v %s 2>/dev/null || true)"
          if [ -n "$resolved" ] && [ -x "$resolved" ]; then
            printf '%%s\\n' "$resolved"
            return 0
          fi
          for candidate in /usr/bin/%s /usr/sbin/%s /usr/local/bin/%s /usr/local/sbin/%s /bin/%s /sbin/%s; do
            if [ -x "$candidate" ]; then
              printf '%%s\\n' "$candidate"
              return 0
            fi
          done
          if [ -n "${REMOTE_ADMIN_PACKAGE_ATOM:-}" ]; then
            package_category="${REMOTE_ADMIN_PACKAGE_ATOM%%/*}"
            package_name="${REMOTE_ADMIN_PACKAGE_ATOM#*/}"
            for contents in /var/db/pkg/"$package_category"/"$package_name"-*/CONTENTS; do
              [ -f "$contents" ] || continue
              candidate="$(awk '$1 == "obj" || $1 == "sym" {print $2}' "$contents" | awk -F/ -v bin="%s" '$NF == bin {print; exit}')"
              if [ -n "$candidate" ] && [ -x "$candidate" ]; then
                printf '%%s\\n' "$candidate"
                return 0
              fi
            done
          fi
          candidate="$(find /usr /usr/local /bin /sbin \\( -type f -o -type l \\) -name %s -perm -111 2>/dev/null | head -n 1 || true)"
          if [ -n "$candidate" ] && [ -x "$candidate" ]; then
            printf '%%s\\n' "$candidate"
            return 0
          fi
          return 1
        }
        if ! resolve_binary_path >/dev/null 2>&1; then
          install_package() {
            tmp_log="$(mktemp)"
            attempt_log="$(mktemp)"
            for py in python3 python3.13 python3.12 python3.11 python3.10; do
              if ! command -v "$py" >/dev/null 2>&1; then
                continue
              fi
              if ! "$py" -c 'import portage' >/dev/null 2>&1; then
                continue
              fi
              : >"$attempt_log"
              if "$py" -c 'import _emerge.main; rc=_emerge.main.emerge_main(["--verbose","--noreplace","%s"]); raise SystemExit(rc if isinstance(rc, int) else 0)' >"$attempt_log" 2>&1; then
                REMOTE_ADMIN_LAST_INSTALLED_BIN="$(resolve_binary_path || true)"
                if [ -n "$REMOTE_ADMIN_LAST_INSTALLED_BIN" ]; then
                  export REMOTE_ADMIN_LAST_INSTALLED_BIN
                  rm -f "$tmp_log"
                  rm -f "$attempt_log"
                  return 0
                fi
                {
                  printf '%%s\\n' "--- $py direct _emerge.main.emerge_main() returned success but binary is still unavailable ---"
                  cat "$attempt_log"
                  printf '\\n'
                } >>"$tmp_log"
              fi
              {
                printf '%%s\\n' "--- $py direct _emerge.main.emerge_main() failed ---"
                cat "$attempt_log"
                printf '\\n'
              } >>"$tmp_log"
              : >"$attempt_log"
              if "$py" -c 'import importlib.util, os, sys, portage; portage_paths=list(getattr(portage, "__path__", []) or []); portage_spec=importlib.util.find_spec("portage"); portage_paths=portage_paths or list((portage_spec.submodule_search_locations) or []) if portage_spec else portage_paths; portage_dir=portage_paths[0] if portage_paths else None; portage_root=os.path.dirname(portage_dir) if portage_dir else None; assert portage_root, "Unable to resolve Portage root"; sys.path.insert(0, portage_root); import _emerge.main; rc=_emerge.main.emerge_main(["--verbose","--noreplace","%s"]); raise SystemExit(rc if isinstance(rc, int) else 0)' >"$attempt_log" 2>&1; then
                REMOTE_ADMIN_LAST_INSTALLED_BIN="$(resolve_binary_path || true)"
                if [ -n "$REMOTE_ADMIN_LAST_INSTALLED_BIN" ]; then
                  export REMOTE_ADMIN_LAST_INSTALLED_BIN
                  rm -f "$tmp_log"
                  rm -f "$attempt_log"
                  return 0
                fi
                {
                  printf '%%s\\n' "--- $py path-adjusted _emerge.main.emerge_main() returned success but binary is still unavailable ---"
                  cat "$attempt_log"
                  printf '\\n'
                } >>"$tmp_log"
              fi
              {
                printf '%%s\\n' "--- $py path-adjusted _emerge.main.emerge_main() failed ---"
                cat "$attempt_log"
                printf '\\n'
              } >>"$tmp_log"
              : >"$attempt_log"
              EMERGE_MAIN="$(find /usr/lib /usr/lib64 /usr/local/lib /usr/local/lib64 /usr/libexec -path '*/_emerge/main.py' 2>/dev/null | head -n 1 || true)"
              if [ -n "$EMERGE_MAIN" ] \
                  && "$py" -c 'import os, runpy, sys; emerge_main=sys.argv[1]; package_atom=sys.argv[2]; sys.path.insert(0, os.path.dirname(os.path.dirname(emerge_main))); mod=runpy.run_path(emerge_main); rc=mod["emerge_main"](["--verbose","--noreplace",package_atom]); raise SystemExit(rc if isinstance(rc, int) else 0)' "$EMERGE_MAIN" %s >"$attempt_log" 2>&1; then
                REMOTE_ADMIN_LAST_INSTALLED_BIN="$(resolve_binary_path || true)"
                if [ -n "$REMOTE_ADMIN_LAST_INSTALLED_BIN" ]; then
                  export REMOTE_ADMIN_LAST_INSTALLED_BIN
                  rm -f "$tmp_log"
                  rm -f "$attempt_log"
                  return 0
                fi
                {
                  printf '%%s\\n' "--- $py filesystem _emerge/main.py emerge_main() returned success but binary is still unavailable ---"
                  printf 'Found: %%s\\n' "$EMERGE_MAIN"
                  cat "$attempt_log"
                  printf 'Installed package dirs:\\n'
                  ls -1d /var/db/pkg/"${REMOTE_ADMIN_PACKAGE_ATOM%%/*}"/"${REMOTE_ADMIN_PACKAGE_ATOM#*/}"-* 2>/dev/null || true
                  printf 'Binary search after install:\\n'
                  find /usr /usr/local /bin /sbin \\( -type f -o -type l \\) -name %s -perm -111 2>/dev/null | head -n 20 || true
                  printf '\\n'
                } >>"$tmp_log"
              fi
              {
                printf '%%s\\n' "--- $py filesystem _emerge/main.py emerge_main() failed ---"
                if [ -n "$EMERGE_MAIN" ]; then
                  printf 'Found: %%s\\n' "$EMERGE_MAIN"
                else
                  printf 'Found: <none>\\n'
                fi
                cat "$attempt_log"
                printf '\\n'
              } >>"$tmp_log"
            done
            echo '--- Calculate install log ---' >&2
            tail -n 40 "$tmp_log" >&2 || cat "$tmp_log" >&2 || true
            rm -f "$tmp_log"
            rm -f "$attempt_log"
            return 1
          }
          if ! install_package; then
            echo 'Failed to install %s on Calculate Linux. Fix the local portage/python setup or install %s manually.' >&2
            exit 1
          fi
        fi
        REMOTE_ADMIN_LAST_INSTALLED_BIN="$(resolve_binary_path || true)"
        export REMOTE_ADMIN_LAST_INSTALLED_BIN
        [ -n "$REMOTE_ADMIN_LAST_INSTALLED_BIN" ] || {
          echo '%s is not available after installation attempt' >&2
          exit 1
        }
        """
        .formatted(
            packageAtom,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            binaryName,
            packageAtom,
            packageAtom,
            packageAtom,
            binaryName,
            displayName,
            displayName,
            displayName);
  }

  private String shellQuote(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }
}
