const passport = require('passport');

// 1. Verify JWT Token using Passport (Stateless: session = false)
const protect = (req, res, next) => {
  passport.authenticate('jwt', { session: false }, (err, user) => {
    if (err || !user) {
      return res.status(401).json({ message: 'Unauthorized: Invalid or missing token' });
    }
    req.user = user;
    next();
  })(req, res, next);
};

// 2. Role-Based Access Control (RBAC) Middleware
const authorizeRoles = (...allowedRoles) => {
  return (req, res, next) => {
    if (!req.user || !allowedRoles.includes(req.user.role)) {
      return res.status(403).json({
        message: `Forbidden: Role '${req.user?.role}' is not allowed to access this route`,
      });
    }

    // Extra security check: Volunteers must be approved by Admin first
    if (req.user.role === 'volunteer' && !req.user.isVerified) {
      return res.status(403).json({
        message: 'Account pending Admin approval. You cannot perform volunteer actions yet.',
      });
    }

    next();
  };
};

module.exports = { protect, authorizeRoles };