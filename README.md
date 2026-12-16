# ElderCare Connect

A full-stack community assistance platform connecting elderly citizens with verified volunteers for daily tasks (grocery assistance, medical appointment support, and household help).

## Tech Stack
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (Fetch API)
- **Backend:** Node.js, Express.js (Hierarchical REST API)
- **Authentication & Security:** Passport.js (Local + JWT strategies), JSON Web Tokens, bcryptjs, express-validator
- **Database:** MongoDB & Mongoose ODM

## Roles & Features
- **Elderly User:** Register/login, manage profile, submit assistance requests, cancel pending requests, and track completed history.
- **Volunteer:** Register (requires Admin approval before accessing requests), accept open requests, and update progress (`In Progress` -> `Completed`).
- **Administrator:** View all registered users, verify/approve pending volunteers, and monitor all platform requests.

## Local Setup Instructions
1. Clone the repository:
   ```bash
   git clone [https://github.com/](https://github.com/)<your-username>/eldercare-connect.git
   cd eldercare-connect/backend

## DevOps: Automated Testing and Deployment
This repo also contains a DevOps workflow built around the app (Git → Selenium → Ansible → Nagios):
- `selenium-tests/` – Java/TestNG Selenium regression and smoke suites
- `ansible/` – playbooks that build an Ubuntu server, deploy the app as a systemd service and install Nagios
- `scripts/pipeline.ps1` – runs the tests and deploys only if they pass

Step-by-step instructions and the demo script are in **[DEVOPS_GUIDE.md](DEVOPS_GUIDE.md)**.
