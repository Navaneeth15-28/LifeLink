import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.backends.backend_pdf import PdfPages

pdf_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_Complete_Project_Overview.pdf"
pdf_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_Complete_Project_Overview.pdf"

RED = "#C62828"
NAVY = "#0F172A"
DARK = "#1E293B"
MUTED = "#475569"

SOFT_BLUE = "#EFF6FF"
BORDER_BLUE = "#93C5FD"
SOFT_RED = "#FEF2F2"
BORDER_RED = "#FCA5A5"
SOFT_GREEN = "#F0FDF4"
BORDER_GREEN = "#86EFAC"
SOFT_AMBER = "#FFFBEB"
BORDER_AMBER = "#FCD34D"
SOFT_PURPLE = "#F5F3FF"
BORDER_PURPLE = "#C4B5FD"
SOFT_SLATE = "#F8FAFC"
BORDER_SLATE = "#CBD5E1"


def new_a4_page():
    fig = plt.figure(figsize=(8.27, 11.69), dpi=300)
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, 8.27)
    ax.set_ylim(0, 11.69)
    ax.axis("off")
    fig.patch.set_facecolor("#FFFFFF")
    return fig, ax


def draw_section(ax, x, y_top, w, h, title, title_bg, body_bg, border_col, items):
    y_bot = y_top - h
    box = patches.FancyBboxPatch(
        (x, y_bot), w, h,
        boxstyle="round,pad=0.04,rounding_size=0.10",
        facecolor=body_bg, edgecolor=border_col, linewidth=1.1, zorder=2
    )
    ax.add_patch(box)

    band = patches.FancyBboxPatch(
        (x + 0.03, y_top - 0.33), w - 0.06, 0.30,
        boxstyle="round,pad=0.02,rounding_size=0.06",
        facecolor=title_bg, edgecolor="none", zorder=3
    )
    ax.add_patch(band)
    ax.text(x + 0.16, y_top - 0.18, title, ha="left", va="center",
            fontsize=10.2, fontweight="bold", color="#FFFFFF", zorder=4)

    cur_y = y_top - 0.47
    for heading, body, gap in items:
        if heading:
            ax.text(x + 0.16, cur_y, heading, ha="left", va="top",
                    fontsize=9.0, fontweight="bold", color=NAVY, zorder=4)
            cur_y -= 0.175
        if body:
            ax.text(x + 0.16, cur_y, body, ha="left", va="top",
                    fontsize=8.5, color=DARK, linespacing=1.32, zorder=4)
            num_lines = body.count("\n") + 1
            cur_y -= (num_lines * 0.165) + gap
        else:
            cur_y -= gap


with PdfPages(pdf_path1) as pdf1, PdfPages(pdf_path2) as pdf2:

    # =========================================================================
    # PAGE 1: Architecture, Privacy, Location & Clinical Safety
    # =========================================================================
    fig1, ax1 = new_a4_page()

    header = patches.FancyBboxPatch(
        (0.45, 10.45), 7.37, 0.85,
        boxstyle="round,pad=0.05,rounding_size=0.12",
        facecolor=RED, edgecolor="none", zorder=2
    )
    ax1.add_patch(header)
    ax1.text(4.135, 11.00, "LifeLink — Complete Project Overview",
             ha="center", va="center", fontsize=16, fontweight="bold", color="#FFFFFF", zorder=3)
    ax1.text(4.135, 10.66, "Blood Donor Finder App  |  Kotlin • MVVM • Material 3 • Firebase Spark Plan • Free Location",
             ha="center", va="center", fontsize=9.2, color="#FFEBEE", zorder=3)

    # 1. Tech Stack & Architecture
    draw_section(
        ax1, 0.45, 10.22, 7.37, 1.55,
        "1. Tech Stack & Architecture",
        NAVY, SOFT_BLUE, BORDER_BLUE,
        [
            ("Android Stack:",
             "• 100% Kotlin, XML + ViewBinding, Material Design 3 (Light & Dark Mode), Navigation Component.\n"
             "• MVVM Pattern (Fragment -> ViewModel -> FirebaseRepository) with LiveData & Kotlin Coroutines.",
             0.08),
            ("Cloud & Free Location Libraries:",
             "• Firebase Authentication (Email/Password + Forgot Password) & Cloud Firestore (Free Spark Plan).\n"
             "• play-services-location (21.3.0), geofire-android-common (3.2.0), and built-in Android Geocoder.",
             0.05)
        ]
    )

    # 2. Privacy-First Data Model & Security Rules
    draw_section(
        ax1, 0.45, 8.47, 7.37, 2.75,
        "2. Privacy-First Data Model & Firestore Security Rules",
        RED, SOFT_RED, BORDER_RED,
        [
            ("Zero-Leakage Phone Protection (@get:Exclude):",
             "• Phone numbers are NEVER stored in public users/{uid} or requests/{id} documents.\n"
             "• Stored in private sub-documents: users/{uid}/private/contact, requests/{id}/private/requesterContact,\n"
             "  and requests/{id}/private/donorContact (revealed ONLY after a donor accepts a request).",
             0.08),
            ("Donor Coordinate Rounding (~1 km Privacy):",
             "• Donor lat/lng are rounded to 2 decimals via GeoUtils.approximate() before saving to Firestore.\n"
             "• Exact home coordinates and phone numbers are never shown in Donor Search or Donor Detail.",
             0.08),
            ("Firestore Security Rules (firestore.rules):",
             "• users/{uid}: Signed-in read; owner-only create/update; lastDonationDate cannot decrease or be >1d future.\n"
             "• requests/{id}: Strict state transitions (Pending -> Accepted -> Fulfilled / Cancelled); no delete.",
             0.05)
        ]
    )

    # 3. Production-Style Location System
    draw_section(
        ax1, 0.45, 5.52, 7.37, 2.40,
        "3. Production-Style Location System (com.example.lifelink.location)",
        "#0369A1", SOFT_PURPLE, BORDER_PURPLE,
        [
            ("Swiggy/Zomato-Style LocationPickerBottomSheet:",
             "• Live search-as-you-type autocomplete (350ms debounced GeocoderHelper.forwardGeocode).\n"
             "• One-tap 'Use current location' with Google's native in-app GPS turn-on dialog (SettingsClient).\n"
             "• RecentLocationsStore saves the last 5 picked places locally for 1-tap switching.",
             0.08),
            ("Geohash Nearby Search (FirebaseRepository):",
             "• searchNearbyDonors(): Queries GeoFire geohash bounds, then filters by exact radius, compatibility,\n"
             "  effectivelyAvailable(), and excludes current user — sorted nearest first.\n"
             "• getRequestsNearDonor(): Filters newest 100 open requests by compatibility & radius, sorted by urgency.",
             0.05)
        ]
    )

    # 4. Clinical Safety: Blood Compatibility & Cooldown
    draw_section(
        ax1, 0.45, 2.92, 7.37, 2.35,
        "4. Clinical Safety: Blood Compatibility & Cooldown Enforcement",
        "#15803D", SOFT_GREEN, BORDER_GREEN,
        [
            ("Bidirectional Blood Compatibility (BloodCompatibility.kt):",
             "• Search direction: A+ search returns A+, A-, O+, O- donors.\n"
             "• Feed direction: O- donor sees all 8 blood groups; AB+ donor sees AB+ requests only.",
             0.08),
            ("Gender-Based Cooldown (90d Male / 120d Female & Other):",
             "• Computed dynamically from users/{uid}.lastDonationDate + gender (no background timers).\n"
             "• Enforced in 4 places: (1) Donor Search, (2) All Requests banner, (3) Request Detail & acceptRequest\n"
             "  Firestore Transaction, and (4) Profile status card + manual date picker (blocks future & earlier dates).",
             0.05)
        ]
    )

    ax1.text(4.135, 0.30, "LifeLink  •  Complete Project Overview  •  Page 1 of 2",
             ha="center", va="center", fontsize=8.5, color=MUTED)

    pdf1.savefig(fig1, bbox_inches=None)
    pdf2.savefig(fig1, bbox_inches=None)
    plt.close(fig1)

    # =========================================================================
    # PAGE 2: Screens, File Map, Verification & Final Checklist
    # =========================================================================
    fig2, ax2 = new_a4_page()

    header2 = patches.FancyBboxPatch(
        (0.45, 10.45), 7.37, 0.85,
        boxstyle="round,pad=0.05,rounding_size=0.12",
        facecolor=NAVY, edgecolor="none", zorder=2
    )
    ax2.add_patch(header2)
    ax2.text(4.135, 11.00, "LifeLink — Screens, File Map & Testing Guide",
             ha="center", va="center", fontsize=16, fontweight="bold", color="#FFFFFF", zorder=3)
    ax2.text(4.135, 10.66, "UI Flows  |  Project Structure  |  Verification Status  |  Emulator Testing",
             ha="center", va="center", fontsize=9.2, color="#CBD5E1", zorder=3)

    # 5. All Implemented Screens
    draw_section(
        ax2, 0.45, 10.22, 7.37, 3.05,
        "5. All Implemented Screens & User Flows",
        RED, SOFT_SLATE, BORDER_SLATE,
        [
            ("Splash & Authentication (ui/info, ui/auth):",
             "• SplashFragment: Auto-routes to Home if signed in, else Login.\n"
             "• LoginFragment: Persistent login + self-service 'Forgot Password?' email reset.\n"
             "• RegisterFragment: Name, email, 10-digit phone, age (18-65), blood group, gender, LocationPicker,\n"
             "  approximate-location consent checkbox, and 3 mandatory health eligibility checkboxes.",
             0.08),
            ("Home & Nearby Donor Search (ui/home, ui/donors):",
             "• HomeFragment: Top location bar, availability switch (SetOptions.merge fix), blood group & radius chips.\n"
             "• DonorListFragment & DonorDetailFragment: Distance-sorted cards, expand-radius button, Report user.",
             0.08),
            ("Requests & Directions (ui/requests):",
             "• CreateRequestFragment, AllRequestsFragment (radius chips 10-100 km), MyRequestsFragment (status chips).\n"
             "• RequestDetailFragment: Transaction Accept, ACTION_DIAL Call after accept, Cancel, 'I have donated',\n"
             "  Google Maps 'Get directions' (geo:lat,lng + browser fallback), and Report.",
             0.08),
            ("Profile & Support (ui/profile, ui/info):",
             "• ProfileFragment: Profile card, Add-location banner, Cooldown card, Availability switch + subtitle,\n"
             "  professional ACCOUNT & SUPPORT menu (Donation History, Settings & About, Disclaimer, Logout).",
             0.04)
        ]
    )

    # 6. Key Project Structure
    draw_section(
        ax2, 0.45, 6.97, 7.37, 2.35,
        "6. Key Project Packages & Files",
        "#6D28D9", SOFT_PURPLE, BORDER_PURPLE,
        [
            ("location/:",
             "PlaceInfo.kt, GeoUtils.kt, GeocoderHelper.kt, LocationHelper.kt, RecentLocationsStore.kt,\n"
             "LocationPickerBottomSheet.kt, PlaceSuggestionsAdapter.kt",
             0.07),
            ("model/ & repository/:",
             "User.kt, BloodRequest.kt, DonationRecord.kt, PrivateContact.kt, FirebaseRepository.kt",
             0.07),
            ("utils/:",
             "Constants.kt, BloodCompatibility.kt, CooldownUtils.kt, ErrorUtils.kt",
             0.07),
            ("ui/ & Root:",
             "auth/, home/, donors/, requests/, profile/, info/, MainActivity.kt, nav_graph.xml, firestore.rules",
             0.04)
        ]
    )

    # 7. Build Verification & Final Checklist
    draw_section(
        ax2, 0.45, 4.42, 7.37, 3.65,
        "7. Verification Status & Final Testing Checklist",
        "#B45309", SOFT_AMBER, BORDER_AMBER,
        [
            ("Build & Automated Unit Tests (Verified):",
             "• .\\gradlew assembleDebug testDebugUnitTest -> BUILD SUCCESSFUL (0 errors).\n"
             "• ExampleUnitTest.kt passes all blood compatibility and cooldown boundary tests (89d/90d, 119d/120d).",
             0.08),
            ("Manual Steps in Firebase Console:",
             "1. Copy firestore.rules into Firebase Console -> Firestore Database -> Rules -> Publish.\n"
             "2. Delete any old test users/requests that lack geohash/coordinates or have old public phone fields.\n"
             "3. If Logcat shows an 'index required' link during queries, tap it once to create the index.",
             0.08),
            ("How to Test Location with 2 Accounts on Android Emulator:",
             "• Open Emulator Extended Controls (...) -> Location, set coordinates (e.g., Hebbal 13.0358, 77.5970)\n"
             "  for Account A, then set a point ~3 km away (13.0200, 77.5900) for Account B.\n"
             "• Verify: Toggle 'Available to donate' works without 'not found'; 5 km search finds Account A\n"
             "  sorted nearest first; 'I have donated' hides donor immediately and disables Accept.",
             0.04)
        ]
    )

    ax2.text(4.135, 0.30, "LifeLink  •  Complete Project Overview  •  Page 2 of 2",
             ha="center", va="center", fontsize=8.5, color=MUTED)

    pdf1.savefig(fig2, bbox_inches=None)
    pdf2.savefig(fig2, bbox_inches=None)
    plt.close(fig2)

print("Generated complete 2-page PDF successfully at:", pdf_path1)
