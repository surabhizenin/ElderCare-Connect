require('dotenv').config();
const express = require('express');
const cors = require('cors');
const passport = require('passport');
const connectDB = require('./config/db');

// 1. Connect to MongoDB
connectDB();

const app = express();

// 2. Global Middleware
app.use(cors());
app.use(express.json());

// 3. Initialize Passport
app.use(passport.initialize());
require('./config/passport')(passport);

// 4. Hierarchical Routes
app.use('/api/auth', require('./routes/authRoutes'));
app.use('/api/requests', require('./routes/requestRoutes'));
app.use('/api/admin', require('./routes/adminRoutes'));

// Test Route
app.get('/', (req, res) => {
  res.json({ message: 'Elder Care API is live!' });
});

// 5. Start Server
const PORT = process.env.PORT || 5000;
app.listen(PORT, () => {
  console.log(`Server running on http://localhost:${PORT}`);
});
