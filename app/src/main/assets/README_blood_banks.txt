HOW TO UPDATE blood_banks.json
==============================

1. The entries currently in blood_banks.json are marked as SAMPLE and have empty phone numbers.
2. Before submitting or releasing the app, replace them with real, verified blood banks, hospitals, and helplines in your region.
3. IMPORTANT: Always verify every phone number, address, and operating hours directly with the organisation or official government portal (https://www.eraktkosh.in) before adding it here.
4. Keep the JSON array format intact:
   - "type" must be one of: "Blood Bank", "Hospital", or "Helpline".
   - If you leave "phone" as "", the Call button is automatically hidden in the app.
