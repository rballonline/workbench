// Stands in for the gateway: it sets the card id on every /api request, replacing any value the
// browser sent. Pick the user with `CARD_ID=bob npm start`.
module.exports = {
  '/api': {
    target: 'http://localhost:8080',
    secure: false,
    headers: { 'X-Card-Id': process.env.CARD_ID || 'alice' }
  },
  '/ws': {
    target: 'ws://localhost:8080',
    secure: false,
    ws: true
  }
};
