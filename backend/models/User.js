const mongoose = require('mongoose');

const userSchema = new mongoose.Schema(
  {
    name: {
      type: String,
      required: [true, 'Name is required'],
      trim: true,
    },
    email: {
      type: String,
      required: [true, 'Email is required'],
      unique: true,
      lowercase: true,
      trim: true,
    },
    password: {
      type: String,
      required: [true, 'Password is required'],
      minlength: 6,
    },
    phone: {
      type: String,
      required: [true, 'Phone number is required'],
    },
    address: {
      type: String,
      required: [true, 'Address is required'],
    },
    role: {
      type: String,
      enum: ['elderly', 'volunteer', 'admin'],
      default: 'elderly',
    },
    isVerified: {
    type: Boolean,
    default: function () {
      return this.role !== 'volunteer';
    }
  },
  // --- PASTE THIS BLOCK RIGHT AFTER isVerified ---
  idProofNumber: {
    type: String,
    trim: true,
    default: ''
  },
  volunteerBio: {
    type: String,
    trim: true,
    default: ''
  }
  // ----------------------------------------------
}, { timestamps: true });


module.exports = mongoose.model('User', userSchema);