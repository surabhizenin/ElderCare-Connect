const express = require('express');
const router = express.Router();
const { body, validationResult } = require('express-validator');
const AssistanceRequest = require('../models/AssistanceRequest');
const validateRequest = require('../middleware/validate');
const { protect, authorizeRoles } = require('../middleware/authMiddleware');
const validate = (req, res, next) => {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({ message: errors.array()[0].msg, errors: errors.array() });
  }
  next();
};

// @route   POST /api/requests
// @desc    Elderly user submits a new assistance request
router.post(
  '/',
  protect,
  authorizeRoles('elderly'),
  [
    body('category')
      .isIn(['Grocery Assistance', 'Medical Appointment', 'Household Assistance'])
      .withMessage('Invalid assistance category'),
    body('description').notEmpty().withMessage('Description is required'),
    body('location').notEmpty().withMessage('Location is required'),
    body('preferredDate')
      .notEmpty().withMessage('Preferred date is required')
      .isISO8601().withMessage('Invalid date format')
      .custom((value) => {
        const selectedDate = new Date(value);
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        selectedDate.setHours(0, 0, 0, 0);

        if (selectedDate < today) {
          throw new Error('Preferred date cannot be in the past');
        }
        return true;
      }),
  ],
  validateRequest,
  async (req, res) => {
    try {
      const { category, description, location, preferredDate } = req.body;

      const newRequest = await AssistanceRequest.create({
        elderlyUser: req.user._id,
        category,
        description,
        location,
        preferredDate,
      });

      res.status(201).json({
        message: 'Assistance request submitted successfully',
        request: newRequest,
      });
    } catch (error) {
      res.status(500).json({ message: 'Server error', error: error.message });
    }
  }
);

// @route   GET /api/requests
// @desc    Get requests filtered automatically by user role
router.get('/', protect, async (req, res) => {
  try {
    let filter = {};

    if (req.user.role === 'elderly') {
      // Elderly users only see their own requests
      filter = { elderlyUser: req.user._id };
    } else if (req.user.role === 'volunteer') {
      // Verified volunteers see open Pending requests OR tasks assigned to them
      if (!req.user.isVerified) {
        return res.status(403).json({ message: 'Account pending Admin approval.' });
      }
      filter = {
        $or: [{ status: 'Pending' }, { volunteer: req.user._id }],
      };
    }
    // Admin sees everything (filter remains {})

    const requests = await AssistanceRequest.find(filter)
      .populate('elderlyUser', 'name phone address')
      .populate('volunteer', 'name phone')
      .sort({ createdAt: -1 });

    res.json(requests);
  } catch (error) {
    res.status(500).json({ message: 'Server error', error: error.message });
  }
});

// @route   PATCH /api/requests/:id/accept
// @desc    Verified volunteer accepts a Pending request
router.patch('/:id/accept', protect, authorizeRoles('volunteer'), async (req, res) => {
  try {
    const request = await AssistanceRequest.findById(req.params.id);

    if (!request) {
      return res.status(404).json({ message: 'Assistance request not found' });
    }
    if (request.status !== 'Pending') {
      return res.status(400).json({ message: 'This request is no longer available' });
    }

    request.volunteer = req.user._id;
    request.status = 'Accepted';
    await request.save();

    res.json({ message: 'Request accepted successfully', request });
  } catch (error) {
    res.status(500).json({ message: 'Server error', error: error.message });
  }
});

// @route   PATCH /api/requests/:id/status
// @desc    Assigned volunteer updates progress (In Progress / Completed)
router.patch(
  '/:id/status',
  protect,
  authorizeRoles('volunteer'),
  [
    body('status')
      .isIn(['In Progress', 'Completed'])
      .withMessage('Status must be In Progress or Completed'),
  ],
  validateRequest,
  async (req, res) => {
    try {
      const request = await AssistanceRequest.findById(req.params.id);

      if (!request) {
        return res.status(404).json({ message: 'Assistance request not found' });
      }

      // Ensure ONLY the assigned volunteer can update this task
      if (!request.volunteer || request.volunteer.toString() !== req.user._id.toString()) {
        return res.status(403).json({ message: 'Only the assigned volunteer can update status' });
      }

      request.status = req.body.status;
      await request.save();

      res.json({ message: `Status updated to ${request.status}`, request });
    } catch (error) {
      res.status(500).json({ message: 'Server error', error: error.message });
    }
  }
);

// @route   DELETE /api/requests/:id
// @desc    Elderly user cancels their Pending request (or Admin removes it)
router.delete('/:id', protect, authorizeRoles('elderly', 'admin'), async (req, res) => {
  try {
    const request = await AssistanceRequest.findById(req.params.id);

    if (!request) {
      return res.status(404).json({ message: 'Assistance request not found' });
    }

    // Elderly users can only delete their own Pending requests
    if (req.user.role === 'elderly') {
      if (request.elderlyUser.toString() !== req.user._id.toString()) {
        return res.status(403).json({ message: 'Not authorized to cancel this request' });
      }
      if (request.status !== 'Pending') {
        return res.status(400).json({ message: 'Cannot cancel a request already accepted' });
      }
    }

    await request.deleteOne();
    res.json({ message: 'Request cancelled and deleted' });
  } catch (error) {
    res.status(500).json({ message: 'Server error', error: error.message });
  }
});

module.exports = router;