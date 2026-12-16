# ElderCare Connect – Automated Web Application Testing and Deployment

DevOps experiment using **Git, Selenium, Ansible and Nagios**.

```
Developer ──► Git/GitHub ──► Selenium (local) ──► Ansible ──► Ubuntu VM ──► Selenium smoke ──► Nagios
             version control   tests must pass    deploys      runs app       verifies deploy     monitors
```

---

## 0. What's in this repo now

| Folder / file | Purpose |
|---|---|
| `backend/`, `frontend/` | The ElderCare Connect app (with the deployment fixes below) |
| `selenium-tests/` | Java + Maven + TestNG + Page Object Model UI tests (22 regression + 2 smoke test cases) |
| `ansible/` | Inventory, playbooks and roles that build the server and deploy the app |
| `ansible/roles/nagios/` | Nagios Core install and ElderCare monitoring config |
| `scripts/pipeline.ps1` | One command: test → block or deploy → smoke test the server |

### Application changes made for deployment (commit these first)

| Change | Why |
|---|---|
| Express now serves `frontend/` (`server.js`) | Before, the HTML files were opened separately and called `http://localhost:5000`. On a VM, your laptop's browser would call *your laptop*, not the server. Now the whole app runs on one port: `http://VM-IP:5000` |
| `API_URL` is `/api` (same origin) in both HTML files | Same reason; it still falls back to localhost if you open the file directly |
| New `GET /api/health` | Returns `200 {"status":"UP","database":"connected"}` or `503 DEGRADED` if MongoDB is down. Used by Ansible, the smoke test and Nagios |
| `GET /` → JSON message moved to `GET /api` | The root now serves the login page |
| New `GET /api/auth/profile` | The dashboard called it but it didn't exist, so the **My Profile card stayed on "Loading..."** forever |
| `loadProfile()` called on page load | It was defined but never called |
| Removed the duplicate `POST /register` route; added `validate` to the real one | There were two `/register` handlers. Express only used the first one, and that one never checked validation results, so the server **accepted invalid emails** (e.g. `not-an-email`). The second copy (which also skipped password hashing) was dead code |

These are real defects that the Selenium suite now covers (TC_LOG_01 checks the profile email, TC_REG_07 checks server-side email validation). They make good material for the "bugs found by automated testing" section of your record.

> Note for your record (not changed): anyone can register as **Administrator** from the public form. That's fine for a lab demo but would be a security issue in production.

---

## Phase 1 – Run the app locally (Windows)

1. Install **Node.js 22 LTS**, **MongoDB Community Server** (as a Windows service), **Git**, **Google Chrome**, **JDK 17+** and **Maven**.
2. Create `backend/.env` from `.env.example`:
   ```
   PORT=5000
   MONGO_URI=mongodb://127.0.0.1:27017/eldercare_db
   JWT_SECRET=any-long-random-string
   ```
3. Start it:
   ```powershell
   cd backend
   npm install
   npm start
   ```
4. Open **http://localhost:5000** (not the HTML file). Check **http://localhost:5000/api/health** shows `UP`.

---

## Phase 2 – Git

Commit the work in small, meaningful steps so the history tells the story (good for Demo 1):

```powershell
git checkout -b devops-pipeline
git add backend frontend
git commit -m "Serve frontend from Express, add /api/health and profile endpoint, fix register validation"
git add selenium-tests
git commit -m "Add Selenium TestNG regression and smoke suites"
git add ansible scripts .gitignore
git commit -m "Add Ansible deployment, Nagios monitoring and pipeline script"
git add DEVOPS_GUIDE.md
git commit -m "Add DevOps experiment guide"
git push -u origin devops-pipeline
```

Then merge to `main` (pull request on GitHub, or `git checkout main && git merge devops-pipeline && git push`).

> **Important:** Ansible deploys whatever is on GitHub (`app_repo` / `app_branch` in `ansible/group_vars/all/vars.yml`). Always **push before you deploy**. If you deploy from a fork, change `app_repo`.

Useful demo commands: `git log --oneline --graph`, `git diff HEAD~1`, `git show <sha>`.

---

## Phase 3 – Selenium tests

Requirements: JDK 17+, Maven, Chrome. Selenium Manager downloads the matching ChromeDriver automatically.

```powershell
cd selenium-tests
mvn test                                   # full regression vs http://localhost:5000
mvn test "-DdemoDelayMs=700"               # slows each step so faculty can watch
mvn test "-Dheadless=true"                 # no browser window
mvn test "-Dtest=LoginTests"               # one class
mvn test "-DsuiteXml=smoke.xml" "-DbaseUrl=http://192.168.56.10:5000"   # smoke vs VM
```

Reports: `selenium-tests/target/surefire-reports/index.html` and `emailable-report.html`.
Failure screenshots: `selenium-tests/target/screenshots/`.

**Design:** tests *arrange* data through the REST API (create users, approve volunteers, create requests — fast and independent) and *assert* behaviour through the browser. Every test uses unique emails, so you can re-run without clearing the database.

### Test cases

| ID | Area | Scenario |
|---|---|---|
| TC_REG_01 | Registration | Elderly user registers with valid details → dashboard |
| TC_REG_02 | Registration | Volunteer role reveals ID proof and background fields |
| TC_REG_03 | Registration | Volunteer registers → "pending Admin approval" |
| TC_REG_04 | Registration | Duplicate email → "User already exists with this email" |
| TC_REG_05 | Registration | Password < 6 chars blocked by the form |
| TC_REG_06 | Registration | Volunteer without ID proof blocked |
| TC_REG_07 | Registration | Server rejects invalid email (API) |
| TC_LOG_01 | Login | Valid login → elderly dashboard, profile loads |
| TC_LOG_02 | Login | Wrong password → error |
| TC_LOG_03 | Login | Unknown email → error |
| TC_LOG_04 | Login | Admin sees admin panel and "All Platform Requests" |
| TC_LOG_05 | Login | Logout returns to login; dashboard redirects when logged out |
| TC_VOL_01 | Volunteer | Unapproved volunteer is blocked |
| TC_VOL_02 | Volunteer | Approved volunteer sees pending requests |
| TC_VOL_03 | Volunteer | Accept → In Progress → Completed (moves to history) |
| TC_ELD_01 | Elderly | Create request → listed as Pending |
| TC_ELD_02 | Elderly | Past date blocked in browser and rejected by server |
| TC_ELD_03 | Elderly | Cancel a Pending request |
| TC_ELD_04 | Elderly | Volunteer's status change is visible to the elderly user |
| TC_ADM_01 | Admin | Admin panel lists users |
| TC_ADM_02 | Admin | Admin approves a volunteer → Verified |
| TC_ADM_03 | Admin | Admin sees requests from all users |
| SMOKE | Smoke | `/api/health` is UP; home page title and login form load (+ TC_LOG_01) |

### Demonstrating a failing test

Introduce a deliberate bug, run the suite, show the red result and screenshot, then revert:

```js
// backend/routes/authRoutes.js – inside the /login handler
return res.status(400).json({ message: 'Invalid email or password' });   // put this as the first line
```
Restart the backend → `mvn test -Dtest=LoginTests` → TC_LOG_01, TC_LOG_04, TC_LOG_05 fail. Revert with `git checkout -- backend/routes/authRoutes.js`.

---

## Phase 4 – Ubuntu Server VM (VirtualBox)

1. VirtualBox → New VM: **Ubuntu Server 24.04 LTS**, 2 CPUs, 4 GB RAM, 25 GB disk.
2. **Network:** Adapter 1 = **NAT** (internet), Adapter 2 = **Host-only Adapter** (`VirtualBox Host-Only Ethernet Adapter`, usually 192.168.56.0/24).
3. During install: username **`devops`**, tick **Install OpenSSH server**.
4. Give the host-only adapter a fixed IP. Find its name with `ip a` (usually `enp0s8`), then:
   ```bash
   sudo nano /etc/netplan/60-hostonly.yaml
   ```
   ```yaml
   network:
     version: 2
     ethernets:
       enp0s8:
         addresses: [192.168.56.10/24]
   ```
   ```bash
   sudo chmod 600 /etc/netplan/60-hostonly.yaml && sudo netplan apply
   ```
5. Let Ansible use sudo without a password (lab VM only):
   ```bash
   echo "devops ALL=(ALL) NOPASSWD:ALL" | sudo tee /etc/sudoers.d/devops
   ```
6. **MongoDB check:** MongoDB 8 needs the AVX CPU instruction. Run `grep -c avx /proc/cpuinfo` on the VM. If it prints `0` (common when Hyper-V/WSL2 is on, because VirtualBox then runs on top of Hyper-V), use **MongoDB Atlas** free tier instead: set `use_local_mongodb: false` and `mongo_uri: "mongodb+srv://..."` in `vars.yml` (put the URI in the vault if it contains a password).

---

## Phase 5 – Ansible deployment

Ansible doesn't run natively on Windows, so use **WSL (Ubuntu)** as the control node.

```powershell
wsl --install -d Ubuntu          # once, then reboot
```
Inside WSL:
```bash
sudo apt update && sudo apt install -y ansible git
# Clone into the WSL home, NOT /mnt/c/... (Ansible ignores ansible.cfg in world-writable Windows folders)
git clone https://github.com/surabhizenin/eldercare-connect.git ~/eldercare-connect
cd ~/eldercare-connect/ansible

ssh-keygen -t ed25519            # press Enter for defaults
ssh-copy-id devops@192.168.56.10

cp group_vars/all/vault.yml.example group_vars/all/vault.yml
nano group_vars/all/vault.yml    # set a JWT secret and a Nagios password
ansible-vault encrypt group_vars/all/vault.yml

ansible webserver -m ping                       # expect "pong"
ansible-playbook site.yml --ask-vault-pass      # full build: Node, MongoDB, app, Nagios (~5-10 min first time)
```

What `site.yml` does:

| Role | Tasks |
|---|---|
| `common` | apt update, git/curl/acl/ufw, firewall allows 22, 5000, 80 |
| `mongodb` | MongoDB apt repo, install, start and enable `mongod` |
| `nodejs` | NodeSource repo, Node.js 22 |
| `app` | `eldercare` system user, `git clone` from GitHub, `npm ci`, `.env` from template (secrets from the vault), systemd unit `eldercare.service`, restart only if something changed, **health check must return 200** |
| `nagios` | Nagios 4 + plugins + Apache, ElderCare checks, web login |

Open **http://192.168.56.10:5000** from Windows.

Re-deploy after a code change (what the pipeline uses):
```bash
ansible-playbook deploy.yml --ask-vault-pass
ansible-playbook deploy.yml --ask-vault-pass -e app_version=<old-commit-sha>   # rollback demo
```
Run it twice to show **idempotency**: the second run reports `changed=0`.

On the VM: `systemctl status eldercare`, `journalctl -u eldercare -f`.

---

## Phase 6 – Nagios monitoring

Installed by `site.yml`. Open **http://192.168.56.10/nagios4** → user `nagiosadmin`, the password from your vault → **Services**.

| Service | Plugin | Alert when |
|---|---|---|
| Server Ping | check_ping | VM unreachable / packet loss |
| CPU Load | check_load (per CPU) | WARN > 0.9, CRIT > 1.5 |
| Memory Usage | check_mem.sh (custom) | WARN 80%, CRIT 90% used |
| Disk Usage | check_disk / | WARN < 20% free, CRIT < 10% |
| ElderCare Backend Service | check_systemd_service.sh (custom) | `eldercare` not active |
| Node.js Process | check_procs | no `node server.js` process |
| HTTP API Health | check_http /api/health, expects `UP` | non-200 or slow |
| HTTP Frontend | check_http /, expects `ElderCare` | page not served |
| MongoDB Port | check_tcp 27017 | database not listening |

Checks run every minute and a failure is confirmed after two attempts. During the demo, open a service and click **Re-schedule the next check** to see the change immediately.

### Failure scenarios to demonstrate

| Do this on the VM | Nagios shows | Then |
|---|---|---|
| `sudo systemctl stop eldercare` | Backend Service, Node.js Process, HTTP API, HTTP Frontend → **CRITICAL** | `sudo systemctl start eldercare` → all **OK** (recovery) |
| `sudo pkill -9 -f "node server.js"` | brief CRITICAL, then OK by itself | systemd `Restart=on-failure` brought it back (self-healing) |
| `sudo systemctl stop mongod` | MongoDB Port + **HTTP API Health CRITICAL** (503 DEGRADED) | Shows why a deep health check beats a simple port check. `sudo systemctl start mongod`, then `sudo systemctl restart eldercare` |

---

## Phase 7 – Pipeline and final demonstration

`scripts/pipeline.ps1` (run in PowerShell from the repo root, with the local app running):

1. Checks local `/api/health`
2. Runs the full Selenium regression suite — **if any test fails, deployment is blocked**
3. Runs `ansible-playbook deploy.yml` inside WSL (after `git pull`)
4. Runs the smoke suite against `http://VM-IP:5000`

```powershell
.\scripts\pipeline.ps1 -VmIp 192.168.56.10
```
Logs are saved in `pipeline-logs/`.

### Suggested demo script (~15 min)

1. **Git (2 min):** GitHub repo, commit history, `git log --oneline`. Make a small visible change (e.g. login page subtitle), commit and push.
2. **Selenium (4 min):** `mvn test "-DdemoDelayMs=700" "-Dtest=LoginTests,AdminTests"` so the browser is visible. Open the TestNG report.
3. **Blocked deployment (2 min):** add the deliberate login bug, run `pipeline.ps1` → tests fail → "deployment BLOCKED". Revert.
4. **Deployment (3 min):** run `pipeline.ps1` → tests pass → Ansible output (`changed`/`ok`, health check) → smoke tests pass.
5. **Live app (1 min):** open `http://192.168.56.10:5000`, log in, show your change is live.
6. **Monitoring (3 min):** Nagios all green → `systemctl stop eldercare` → CRITICAL → start → OK. Optionally the `pkill -9` self-healing and `mongod` scenarios.

### Evidence to capture for the record

- Screenshot of `git log` and the GitHub commits
- TestNG report: one all-pass run and one run with failures (plus a failure screenshot)
- Pipeline output: blocked run and successful run
- Ansible recap: first run (`changed>0`) and second run (`changed=0`)
- App in the browser at the VM IP
- Nagios: all OK, CRITICAL after stopping the service, OK after recovery

---

## Troubleshooting

| Problem | Fix |
|---|---|
| Profile/requests don't load, "Cannot connect to backend" | Open the app through `http://localhost:5000`, not by double-clicking the HTML file |
| `ansible ... UNREACHABLE` | `ping 192.168.56.10` from WSL and Windows; check the host-only IP with `ip a` on the VM; `ssh devops@192.168.56.10` must work without a password. If WSL can't reach the host-only network, enable mirrored networking (`networkingMode=mirrored` in `%UserProfile%\.wslconfig`) or use a Bridged adapter |
| `[WARNING] Ansible is being run in a world writable directory` | You're in `/mnt/c/...`; use the clone in `~/eldercare-connect` |
| `Missing sudo password` | Add the NOPASSWD sudoers line (Phase 4.5) or add `-K` |
| `mongod` fails with status `ILL` / core dump | No AVX in the VM. Use Atlas (Phase 4.6) |
| Health check task fails after deploy | On the VM: `journalctl -u eldercare -n 50` — usually a bad `MONGO_URI` or MongoDB not running |
| `npm ci` fails | `backend/package-lock.json` must be committed and in sync with `package.json` (`npm install` locally, then commit the lock file) |
| Nagios page asks for login repeatedly | Wrong password; re-run `site.yml` after fixing it in the vault |
| Nagios "It appears as though you do not have permission" | Re-run `site.yml` (sets the `authorized_for_*` lines in `cgi.cfg`) |
| Selenium: `SessionNotCreatedException` | Update Chrome; Selenium Manager needs internet the first time to fetch ChromeDriver |
| Tests time out on the VM | Increase wait with `-Dtimeout=20` |
