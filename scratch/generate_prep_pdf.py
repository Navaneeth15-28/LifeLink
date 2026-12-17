import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.backends.backend_pdf import PdfPages

pdf_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_Last_Minute_Prep.pdf"
pdf_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_Last_Minute_Prep.pdf"

# A4 size in inches: 8.27 x 11.69
fig = plt.figure(figsize=(8.27, 11.69), dpi=300)
ax = fig.add_axes([0, 0, 1, 1])
ax.set_xlim(0, 8.27)
ax.set_ylim(0, 11.69)
ax.axis("off")

BG = "#FFFFFF"
fig.patch.set_facecolor(BG)

RED_PRIMARY = "#C62828"
NAVY = "#0F172A"
TEXT_DARK = "#1E293B"
TEXT_MUTED = "#475569"
CARD_BG = "#F8FAFC"
CARD_BORDER = "#CBD5E1"
SOFT_RED = "#FEF2F2"
SOFT_BLUE = "#EFF6FF"
SOFT_GREEN = "#F0FDF4"
SOFT_AMBER = "#FFFBEB"

# Top Header Banner
header = patches.FancyBboxPatch(
    (0.45, 10.45), 7.37, 0.85,
    boxstyle="round,pad=0.05,rounding_size=0.12",
    facecolor=RED_PRIMARY, edgecolor="none", zorder=2
)
ax.add_patch(header)
ax.text(4.135, 11.00, "LifeLink — Last-Minute Review Prep (Easy Guide)",
        ha="center", va="center", fontsize=15, fontweight="bold", color="#FFFFFF", zorder=3)
ax.text(4.135, 10.67, "Android Blood Donor Finder App  |  Kotlin + MVVM + Firebase (Free Spark Plan)",
        ha="center", va="center", fontsize=9.5, color="#FFEBEE", zorder=3)


def draw_section(x, y_top, w, h, title, title_bg, body_bg, border_col, lines):
    y_bot = y_top - h
    box = patches.FancyBboxPatch(
        (x, y_bot), w, h,
        boxstyle="round,pad=0.04,rounding_size=0.10",
        facecolor=body_bg, edgecolor=border_col, linewidth=1.1, zorder=2
    )
    ax.add_patch(box)

    band = patches.FancyBboxPatch(
        (x + 0.03, y_top - 0.34), w - 0.06, 0.31,
        boxstyle="round,pad=0.02,rounding_size=0.06",
        facecolor=title_bg, edgecolor="none", zorder=3
    )
    ax.add_patch(band)
    ax.text(x + 0.16, y_top - 0.185, title, ha="left", va="center",
            fontsize=10.5, fontweight="bold", color="#FFFFFF", zorder=4)

    cur_y = y_top - 0.50
    for bold_part, normal_part, gap in lines:
        if bold_part:
            ax.text(x + 0.16, cur_y, bold_part, ha="left", va="top",
                    fontsize=9.2, fontweight="bold", color=NAVY, zorder=4)
            cur_y -= 0.18
        if normal_part:
            ax.text(x + 0.16, cur_y, normal_part, ha="left", va="top",
                    fontsize=8.8, color=TEXT_DARK, linespacing=1.35, zorder=4)
            num_lines = normal_part.count("\n") + 1
            cur_y -= (num_lines * 0.175) + gap
        else:
            cur_y -= gap


# 1. What Our Project Is
draw_section(
    0.45, 10.22, 7.37, 1.18,
    "1. What Our Project Is (Say This First)",
    NAVY, SOFT_BLUE, "#93C5FD",
    [
        ("",
         "\"Our project is LifeLink, an Android app that connects people who need blood with nearby\n"
         "eligible donors. It uses Firebase to store data and keeps everyone's phone number private\n"
         "until a donor actually accepts a blood request.\"",
         0.05)
    ]
)

# 2. What We Fixed / Built in Phase 1
draw_section(
    0.45, 8.84, 7.37, 3.05,
    "2. What We Did in Phase 1 (4 Easy Points)",
    RED_PRIMARY, SOFT_RED, "#FCA5A5",
    [
        ("1) Phone Privacy (private/contact sub-document):",
         "Earlier, phone numbers were saved in the main user profile where anyone could see them.\n"
         "We moved phone numbers to a separate private folder (users/{uid}/private/contact).",
         0.10),
        ("2) Smart Blood Compatibility (BloodCompatibility.kt):",
         "Earlier, searching for A+ only showed A+ donors. Now our app knows medical matching:\n"
         "searching A+ also finds O+, O-, and A- donors (and O- donors can give to all 8 groups).",
         0.10),
        ("3) Gender-Based Cooldown Safety (CooldownUtils.kt):",
         "A donor shouldn't donate again too soon. We added a rule that blocks male donors for\n"
         "90 days and female/other donors for 120 days after a donation.",
         0.10),
        ("4) City Dropdown & Health Check (RegisterFragment.kt):",
         "Changed City from free typing to a fixed dropdown (so 'Bengaluru' vs 'Bangalore' never\n"
         "fails), and added age (18-65) plus 3 mandatory health checkboxes during registration.",
         0.05)
    ]
)

# 3. What to Show on Screen
draw_section(
    0.45, 5.59, 7.37, 1.80,
    "3. What to Show Live on Screen (2-Minute Demo)",
    "#15803D", SOFT_GREEN, "#86EFAC",
    [
        ("Step A — Run Unit Tests (ExampleUnitTest.kt):",
         "Click Run in Android Studio to show green checkmarks for blood matching & 90/120-day math.",
         0.08),
        ("Step B — Show Register Screen:",
         "Show that unticked health boxes or wrong age (under 18 / over 65) blocks registration.",
         0.08),
        ("Step C — Show Firebase Console (Proof of Privacy):",
         "Open a user in Firestore: show NO phone field in 'users', and show phone inside 'private/contact'.",
         0.05)
    ]
)

# 4. Easy Answers to Guide's Questions
draw_section(
    0.45, 3.59, 7.37, 2.95,
    "4. Easy Answers to Common Guide Questions",
    "#B45309", SOFT_AMBER, "#FCD34D",
    [
        ("Q: Why put the phone number in a separate 'private' folder?",
         "A: In Firebase, if someone can read a user document, they can read every field inside it.\n"
         "Putting the phone in a separate sub-document keeps it hidden from strangers.",
         0.10),
        ("Q: What if two donors tap 'Accept' at the exact same time?",
         "A: We used a Firebase Transaction (runTransaction). Only the first donor succeeds,\n"
         "and the second donor gets an 'Already accepted by another donor' message.",
         0.10),
        ("Q: What is left for Phase 2 (Next Review)?",
         "A: Our backend logic is ready. Next, we will finish the Profile, Donor Search, and Request\n"
         "Detail screens (with Call & Map buttons) and publish the Firebase security rules.",
         0.05)
    ]
)

# Footer
ax.text(4.135, 0.32, "LifeLink  •  MAD Project Review-1 Quick Reference Sheet",
        ha="center", va="center", fontsize=8.5, color=TEXT_MUTED)

with PdfPages(pdf_path1) as pdf:
    pdf.savefig(fig, bbox_inches=None)

with PdfPages(pdf_path2) as pdf:
    pdf.savefig(fig, bbox_inches=None)

plt.close(fig)
print("Generated PDF successfully at:", pdf_path1)
