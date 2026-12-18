HOW TO UPDATE blood_banks.json
==============================

1. This file contains verified blood banks, hospital blood centres, and official helplines for Bengaluru / Karnataka, plus an online link to https://www.eraktkosh.in inside the app.
2. You can add more regional or district entries by appending objects to this JSON array.
3. IMPORTANT: Always verify every phone number, address, and operating hours directly with the organisation or official government portal (https://www.eraktkosh.in) before adding it here.
4. Keep the JSON array format intact:
   - "type" must be one of: "Blood Bank", "Hospital", or "Helpline".
   - If you leave "phone" as "", the Call button is automatically hidden in the app.
