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