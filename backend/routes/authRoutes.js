const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const passport = require('passport');
const { body, validationResult } = require('express-validator');
const User = require('../models/User');
const validateRequest = require('../middleware/validate');
const { protect } = require('../middleware/authMiddleware');
const validate = (req, res, next) => {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({ message: errors.array()[0].msg, errors: errors.array() });
  }
  next();
};

// Helper function to generate JWT
const generateToken = (user) => {
  return jwt.sign(
    { id: user._id, role: user.role },
    process.env.JWT_SECRET,
    { expiresIn: '7d' }
  );
};

// @route   POST /api/auth/register
// @desc    Register a new user (elderly, volunteer, or admin)
router.post(
  '/register',
  [
    body('name').notEmpty().withMessage('Name is required'),
    body('email').isEmail().withMessage('Valid email is required'),
    body('password').isLength({ min: 6 }).withMessage('Password must be at least 6 characters'),
    body('phone').notEmpty().withMessage('Phone number is required'),
    body('address').notEmpty().withMessage('Address is required'),
    body('idProofNumber')
      .if(body('role').equals('volunteer'))
      .trim().notEmpty().withMessage('Government ID / Aadhaar number is required for volunteer verification'),
    body('volunteerBio')
      .if(body('role').equals('volunteer'))
      .trim().notEmpty().withMessage('Please provide brief background or experience details'),

  ],
  async (req, res) => {
    const { name, email, password, phone, address, role, idProofNumber, volunteerBio } = req.body;

    try {
      const existingUser = await User.findOne({ email });
      if (existingUser) {
        return res.status(400).json({ message: 'User already exists with this email' });
      }

      // Hash password
      const salt = await bcrypt.genSalt(10);
      const hashedPassword = await bcrypt.hash(password, salt);

      // Create user in MongoDB
      const user = await User.create({
        name,
        email,
        password: hashedPassword,
        phone,
        address,
        role: role || 'elderly',
        idProofNumber: role === 'volunteer' ? idProofNumber : '',
        volunteerBio: role === 'volunteer' ? volunteerBio : '',
      });

      res.status(201).json({
        message: 'Registration successful',
        token: generateToken(user),
        user: {
          id: user._id,
          name: user.name,
          email: user.email,
          role: user.role,
          isVerified: user.isVerified,
        },
      });
    } catch (error) {
      res.status(500).json({ message: 'Server error', error: error.message });
    }
  }
);

// @route   POST /api/auth/login
// @desc    Authenticate user via Passport Local & return JWT
router.post(
  '/register',
  [
    body('name').notEmpty().withMessage('Name is required'),
    body('email').isEmail().withMessage('Valid email is required'),
    body('password').isLength({ min: 6 }).withMessage('Password must be at least 6 characters'),
    body('phone').notEmpty().withMessage('Phone number is required'),
    body('address').notEmpty().withMessage('Address is required'),
    body('idProofNumber')
      .if(body('role').equals('volunteer'))
      .notEmpty().withMessage('Government ID / Aadhaar number is required for volunteer verification'),
    body('volunteerBio')
      .if(body('role').equals('volunteer'))
      .notEmpty().withMessage('Please provide brief background or experience details'),
    validate,
  ],
  async (req, res) => {
    const { name, email, password, role, phone, address, idProofNumber, volunteerBio } = req.body;

    try {
      const existingUser = await User.findOne({ email });
      if (existingUser) {
        return res.status(400).json({ message: 'User already exists with this email' });
      }

      const user = await User.create({
        name,
        email,
        password,
        role: role || 'elderly',
        phone,
        address,
        idProofNumber: role === 'volunteer' ? idProofNumber : '',
        volunteerBio: role === 'volunteer' ? volunteerBio : '',
      });

      res.status(201).json({
        message: 'Registration successful',
        token: generateToken(user),
        user: {
          id: user._id,
          name: user.name,
          email: user.email,
          role: user.role,
          isVerified: user.isVerified,
        },
      });
    } catch (error) {
      res.status(500).json({ message: 'Server error', error: error.message });
    }
  }
);
// @route   PUT /api/auth/profile
// @desc    Update user profile (name, phone, address)
router.put('/profile', protect, async (req, res) => {
  try {
    const { name, phone, address } = req.body;
    const updatedUser = await User.findByIdAndUpdate(
      req.user._id,
      { name, phone, address },
      { new: true, runValidators: true }
    ).select('-password');

    res.json({ message: 'Profile updated', user: updatedUser });
  } catch (error) {
    res.status(500).json({ message: 'Server error', error: error.message });
  }
});
// @route   POST /api/auth/login
// @desc    Authenticate user & return JWT
router.post(
  '/login',
  [
    body('email').isEmail().withMessage('Valid email is required'),
    body('password').notEmpty().withMessage('Password is required'),
    validate,
  ],
  async (req, res) => {
    const { email, password } = req.body;

    try {
      const user = await User.findOne({ email });
      if (!user) {
        return res.status(400).json({ message: 'Invalid email or password' });
      }

      const isMatch = await bcrypt.compare(password, user.password);
      if (!isMatch) {
        return res.status(400).json({ message: 'Invalid email or password' });
      }

      res.json({
        message: 'Login successful',
        token: generateToken(user),
        user: {
          id: user._id,
          name: user.name,
          email: user.email,
          role: user.role,
          isVerified: user.isVerified,
        },
      });
    } catch (error) {
      res.status(500).json({ message: 'Server error', error: error.message });
    }
  }
);

module.exports = router;