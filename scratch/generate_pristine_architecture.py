import matplotlib.pyplot as plt
import matplotlib.patches as patches

# High-resolution architectural diagram setup
fig, ax = plt.subplots(figsize=(16, 11), dpi=300)
ax.set_xlim(0, 16)
ax.set_ylim(0, 11)
ax.axis('off')

# Background canvas
CANVAS_BG = "#F8FAFC"
fig.patch.set_facecolor(CANVAS_BG)

# Color Palette
C_HEADER_BG = "#1E293B"

# Tier container styling
TIER_CLIENT_BG = "#F8FAFC"
TIER_CLIENT_BORDER = "#94A3B8"

TIER_REPO_BG = "#FDF2F8"
TIER_REPO_BORDER = "#DB2777"

TIER_CLOUD_BG = "#F0FDF4"
TIER_CLOUD_BORDER = "#16A34A"

# Component card colors
C_UI_BG = "#E0F2FE"       # Light Sky
C_UI_BORDER = "#0284C7"
C_UI_TEXT = "#0369A1"

C_VM_BG = "#EDE9FE"       # Light Purple
C_VM_BORDER = "#7C3AED"
C_VM_TEXT = "#6D28D9"

C_ENGINE_BG = "#FEF3C7"   # Warm Amber
C_ENGINE_BORDER = "#D97706"
C_ENGINE_TEXT = "#B45309"

C_AUTH_BG = "#FFFFFF"     # Crisp White
C_AUTH_BORDER = "#16A34A"
C_AUTH_TEXT = "#15803D"

C_PUB_BG = "#EFF6FF"      # Soft Ice Blue
C_PUB_BORDER = "#2563EB"
C_PUB_TEXT = "#1D4ED8"

C_PRIV_BG = "#FEE2E2"     # Privacy Alert Red
C_PRIV_BORDER = "#DC2626"
C_PRIV_TEXT = "#991B1B"

# ==============================================================================
# 1. TOP HEADER BANNER
# ==============================================================================
header = patches.FancyBboxPatch((0.8, 9.85), 14.4, 0.85, boxstyle="round,pad=0.08,rounding_size=0.15",
                                facecolor=C_HEADER_BG, edgecolor="#0F172A", linewidth=1.5, zorder=2)
ax.add_patch(header)
ax.text(8.0, 10.42, "LIFELINK: SYSTEM ARCHITECTURE & DATA FLOW", ha='center', va='center',
        fontsize=16, fontweight='bold', color="#FFFFFF", zorder=3)
ax.text(8.0, 10.05, "Android MVVM Pattern  •  Domain Clinical Engine  •  Firestore Sub-Document Privacy Enclave",
        ha='center', va='center', fontsize=9.5, color="#94A3B8", zorder=3)

# Helper function to draw clean rounded cards
def draw_card(x, y, w, h, header_text, bullets, bg_color, border_color, text_color):
    # Main Card
    card = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.08,rounding_size=0.15",
                                 facecolor=bg_color, edgecolor=border_color, linewidth=1.4, zorder=3)
    ax.add_patch(card)
    
    # Header background band
    head_band = patches.FancyBboxPatch((x + 0.05, y + h - 0.55), w - 0.1, 0.50,
                                       boxstyle="round,pad=0.04,rounding_size=0.08",
                                       facecolor=border_color, edgecolor="none", zorder=4)
    ax.add_patch(head_band)
    ax.text(x + w/2, y + h - 0.30, header_text, ha='center', va='center',
            fontsize=10.5, fontweight='bold', color="#FFFFFF", zorder=5)
    
    # Bullet points with generous spacing
    start_y = y + h - 0.85
    spacing = 0.33
    for idx, bullet in enumerate(bullets):
        ax.text(x + 0.25, start_y - (idx * spacing), "•  " + bullet, ha='left', va='top',
                fontsize=8.8, color="#1E293B", zorder=4)

# ==============================================================================
# 2. TIER 1: ANDROID CLIENT (TOP TIER)
# ==============================================================================
t1_box = patches.FancyBboxPatch((0.8, 5.9), 14.4, 3.65, boxstyle="round,pad=0.1,rounding_size=0.2",
                                facecolor=TIER_CLIENT_BG, edgecolor=TIER_CLIENT_BORDER, linewidth=1.5, zorder=1)
ax.add_patch(t1_box)

t1_badge = patches.FancyBboxPatch((1.1, 9.15), 4.2, 0.35, boxstyle="round,pad=0.05,rounding_size=0.08",
                                  facecolor="#334155", edgecolor="#1E293B", zorder=2)
ax.add_patch(t1_badge)
ax.text(3.2, 9.32, "TIER 1: ANDROID CLIENT (MVVM ARCHITECTURE)", ha='center', va='center',
        fontsize=8.5, fontweight='bold', color="#FFFFFF", zorder=3)

# Card 1A: Presentation Layer (UI)
draw_card(1.1, 6.15, 4.2, 2.8,
          "1. Presentation Layer (UI)",
          [
              "Material 3 Views + ViewBinding",
              "Login & Register Screen",
              "3-Point Health Pre-Screening",
              "Home Dashboard & Live Status",
              "Emergency Blood Requests Feed",
              "Profile with Material DatePicker"
          ],
          C_UI_BG, C_UI_BORDER, C_UI_TEXT)

# Card 1B: ViewModel Layer
draw_card(5.9, 6.15, 4.2, 2.8,
          "2. ViewModel Layer (State)",
          [
              "AuthViewModel (Auth & Password Reset)",
              "RequestsViewModel (Feed & Requests)",
              "ProfileViewModel (Donor Availability)",
              "Kotlin Coroutines (viewModelScope)",
              "LiveData Observers (Zero UI Hang)",
              "Screen Rotation State Persistence"
          ],
          C_VM_BG, C_VM_BORDER, C_VM_TEXT)

# Card 1C: Clinical Engine
draw_card(10.7, 6.15, 4.2, 2.8,
          "3. Clinical Domain Engine",
          [
              "BloodCompatibility Matrix (8 Types)",
              "CooldownUtils (90d Male / 120d Female)",
              "Standardized Fixed City Dropdowns",
              "ACID Concurrency Gatekeeper",
              "Real-Time Eligibility Calculator",
              "Input Sanitization & Data Validation"
          ],
          C_ENGINE_BG, C_ENGINE_BORDER, C_ENGINE_TEXT)

# ==============================================================================
# 3. TIER 2: DATA REPOSITORY LAYER (MIDDLE TIER)
# ==============================================================================
repo_box = patches.FancyBboxPatch((0.8, 3.85), 14.4, 1.45, boxstyle="round,pad=0.1,rounding_size=0.18",
                                  facecolor=TIER_REPO_BG, edgecolor=TIER_REPO_BORDER, linewidth=1.5, zorder=2)
ax.add_patch(repo_box)

t2_badge = patches.FancyBboxPatch((1.1, 4.88), 4.8, 0.32, boxstyle="round,pad=0.04,rounding_size=0.08",
                                  facecolor=TIER_REPO_BORDER, edgecolor="#9D174D", zorder=3)
ax.add_patch(t2_badge)
ax.text(3.5, 5.04, "TIER 2: DATA ACCESS LAYER (SINGLE SOURCE OF TRUTH)", ha='center', va='center',
        fontsize=8.5, fontweight='bold', color="#FFFFFF", zorder=4)

ax.text(1.3, 4.45, "FirebaseRepository.kt", fontsize=12, fontweight='bold', color="#831843", zorder=4)
ax.text(1.3, 4.10,
        "• Coordinates All Cloud Services   • Executes Atomic WriteBatches   • Runs ACID Transactions (runTransaction)   • Decouples App from Firestore",
        fontsize=8.8, color="#374151", zorder=4)

# ==============================================================================
# 4. TIER 3: GOOGLE FIREBASE CLOUD (BOTTOM TIER)
# ==============================================================================
cloud_box = patches.FancyBboxPatch((0.8, 0.4), 14.4, 2.9, boxstyle="round,pad=0.1,rounding_size=0.2",
                                   facecolor=TIER_CLOUD_BG, edgecolor=TIER_CLOUD_BORDER, linewidth=1.5, zorder=1)
ax.add_patch(cloud_box)

t3_badge = patches.FancyBboxPatch((1.1, 2.88), 5.4, 0.32, boxstyle="round,pad=0.05,rounding_size=0.08",
                                  facecolor="#166534", edgecolor="#14532D", zorder=2)
ax.add_patch(t3_badge)
ax.text(3.8, 3.04, "TIER 3: GOOGLE FIREBASE CLOUD BACKEND (Free Spark Plan)", ha='center', va='center',
        fontsize=8.5, fontweight='bold', color="#FFFFFF", zorder=3)

# Card 3A: Firebase Auth
draw_card(1.1, 0.6, 4.2, 2.15,
          "Firebase Authentication",
          [
              "Email & Password Identity Store",
              "Self-Service Password Reset Gateway",
              "JWT Auth Token Security",
              "Zero Plaintext Password Exposure"
          ],
          C_AUTH_BG, C_AUTH_BORDER, C_AUTH_TEXT)

# Card 3B: Public Firestore
draw_card(5.9, 0.6, 4.2, 2.15,
          "Cloud Firestore (Public Queries)",
          [
              "users/{uid} (Public Donor Catalog)",
              "requests/{id} (Active Blood Feed)",
              "Name, Blood Group, City, Age, Urgency",
              "NOTE: Phone Numbers STRIPPED OUT"
          ],
          C_PUB_BG, C_PUB_BORDER, C_PUB_TEXT)

# Card 3C: Private Enclave (Zero-Leakage)
draw_card(10.7, 0.6, 4.2, 2.15,
          "Private Enclave (Zero-Leakage)",
          [
              "users/{uid}/private/contact (Owner only)",
              "requests/{id}/private/* (Mutual Accept)",
              "donations/{id} (Donor History Logs)",
              "Guaranteed Document-Level Isolation"
          ],
          C_PRIV_BG, C_PRIV_BORDER, C_PRIV_TEXT)

# ==============================================================================
# 5. CONNECTOR ARROWS WITH PILL LABELS
# ==============================================================================
def draw_connector(x1, y1, x2, y2, label):
    # Arrow line
    ax.annotate("", xy=(x2, y2), xytext=(x1, y1),
                arrowprops=dict(arrowstyle="<->", color="#475569", lw=1.5, mutation_scale=12), zorder=5)
    
    # Center pill label with white background
    mid_x = (x1 + x2) / 2
    mid_y = (y1 + y2) / 2
    ax.text(mid_x, mid_y, label, ha="center", va="center", fontsize=7.5, fontweight="bold",
            color="#0F172A",
            bbox=dict(boxstyle="round,pad=0.25", facecolor="#FFFFFF", edgecolor="#94A3B8", lw=0.9), zorder=6)

# Horizontal arrows within Tier 1
draw_connector(5.3, 7.55, 5.9, 7.55, "UI Events / State")
draw_connector(10.1, 7.55, 10.7, 7.55, "Clinical Checks")

# Vertical arrows: Tier 1 to Tier 2 (Repository)
draw_connector(8.0, 6.15, 8.0, 5.30, "Repository Calls (Coroutines I/O)")

# Vertical arrows: Tier 2 to Tier 3 (Cloud Backend)
draw_connector(3.2, 3.85, 3.2, 2.75, "Auth SDK")
draw_connector(8.0, 3.85, 8.0, 2.75, "Public Batch Writes")
draw_connector(12.8, 3.85, 12.8, 2.75, "ACID runTransaction")

plt.tight_layout()
out_img = r"C:\Users\nava6\LifeLink3\LifeLink_System_Architecture.png"
plt.savefig(out_img, dpi=300, bbox_inches='tight', facecolor=fig.get_facecolor(), edgecolor='none')
plt.close()
print("Generated pristine architecture diagram at:", out_img)

# Update Slide 8 in PowerPoint
import pptx
from pptx.util import Inches

prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"
prs = pptx.Presentation(prs_path1)
slide8 = prs.slides[7]

# Remove previous image
for s in list(slide8.shapes):
    if s.shape_type == pptx.enum.shapes.MSO_SHAPE_TYPE.PICTURE:
        sp = s._element
        sp.getparent().remove(sp)

# Add clean diagram to Slide 8
slide8.shapes.add_picture(out_img, Inches(0.4), Inches(1.6), Inches(9.2), Inches(5.4))
prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 8 in LifeLink_MAD_Review1_Presentation.pptx!")
