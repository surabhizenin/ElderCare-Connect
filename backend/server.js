require('dotenv').config();
const path = require('path');
const express = require('express');
const mongoose = require('mongoose');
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

// API info route (was GET / — the root now serves the frontend)
app.get('/api', (req, res) => {
  res.json({ message: 'Elder Care API is live!' });
});

// Health check used by Nagios and the deployment smoke test.
// 200 = API up and MongoDB connected, 503 = API up but database down.
app.get('/api/health', (req, res) => {
  const dbUp = mongoose.connection.readyState === 1;
  res.status(dbUp ? 200 : 503).json({
    status: dbUp ? 'UP' : 'DEGRADED',
    database: dbUp ? 'connected' : 'disconnected',
    uptimeSeconds: Math.round(process.uptime()),
  });
});

// Serve the frontend from the same server, so the deployed app needs one port
app.use(express.static(path.join(__dirname, '..', 'frontend')));

// 5. Start Server
const PORT = process.env.PORT || 5000;
app.listen(PORT, () => {
  console.log(`Server running on http://localhost:${PORT}`);
});
