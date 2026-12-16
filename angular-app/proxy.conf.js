// Stands in for the gateway: it sets the user id on every /api request, replacing any value the
// browser sent. Pick the user with `USER_ID=bob npm start`.
module.exports = {
  '/api': {
    target: 'http://localhost:8080',
    secure: false,
    headers: { 'X-User-Id': process.env.USER_ID || 'alice' }
  },
  '/ws': {
    target: 'ws://localhost:8080',
    secure: false,
    ws: true
  }
};
