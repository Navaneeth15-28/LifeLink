import matplotlib.pyplot as plt
import matplotlib.patches as patches

# High-resolution architectural diagram setup
fig, ax = plt.subplots(figsize=(15, 9.5), dpi=300)
ax.set_xlim(0, 15)
ax.set_ylim(0, 9.5)
ax.axis('off')

# Background canvas
CANVAS_BG = "#F8FAFC"
fig.patch.set_facecolor(CANVAS_BG)

# Professional Color Palette
C_HEADER_BG = "#0F172A"
C_CLIENT_BG = "#F1F5F9"
C_CLIENT_BORDER = "#94A3B8"
C_CLOUD_BG = "#F0FDF4"
C_CLOUD_BORDER = "#16A34A"

# Card colors
CARD_UI_BG = "#E0F2FE"       # Light Sky
CARD_UI_BORDER = "#0284C7"
CARD_UI_TITLE = "#0369A1"

CARD_VM_BG = "#EDE9FE"       # Light Purple
CARD_VM_BORDER = "#7C3AED"
CARD_VM_TITLE = "#6D28D9"

CARD_ENGINE_BG = "#FEF3C7"   # Warm Amber
CARD_ENGINE_BORDER = "#D97706"
CARD_ENGINE_TITLE = "#B45309"

CARD_REPO_BG = "#FCE7F3"     # Soft Rose
CARD_REPO_BORDER = "#DB2777"
CARD_REPO_TITLE = "#BE185D"

CARD_AUTH_BG = "#FFFFFF"     # Clean White
CARD_AUTH_BORDER = "#16A34A"
CARD_AUTH_TITLE = "#15803D"

CARD_DB_BG = "#FEE2E2"       # Privacy Enclave Red
CARD_DB_BORDER = "#DC2626"
CARD_DB_TITLE = "#991B1B"

# 1. Main Title Banner at Top
title_box = patches.FancyBboxPatch((0.6, 8.4), 13.8, 0.85, boxstyle="round,pad=0.1,rounding_size=0.15",
                                  facecolor="#1E293B", edgecolor="#0F172A", linewidth=1.5, zorder=2)
ax.add_patch(title_box)
ax.text(7.5, 8.85, "LifeLink: System Design & Software Architecture", ha='center', va='center',
        fontsize=16, fontweight='bold', color="#FFFFFF", zorder=3)
ax.text(7.5, 8.52, "Android MVVM Pattern • Domain Clinical Engine • Firestore Sub-Document Privacy Enclave",
        ha='center', va='center', fontsize=9.5, color="#94A3B8", zorder=3)

# 2. Big Client Container Box
client_box = patches.FancyBboxPatch((0.6, 3.8), 13.8, 4.35, boxstyle="round,pad=0.1,rounding_size=0.2",
                                   facecolor="#F8FAFC", edgecolor="#64748B", linewidth=1.5, linestyle="-", zorder=1)
ax.add_patch(client_box)

# Badge for Client Layer
badge_client = patches.FancyBboxPatch((0.9, 7.85), 3.4, 0.38, boxstyle="round,pad=0.05,rounding_size=0.1",
                                     facecolor="#334155", edgecolor="#1E293B", zorder=2)
ax.add_patch(badge_client)
ax.text(2.6, 8.04, "CLIENT LAYER (Android Application)", ha='center', va='center',
        fontsize=9, fontweight='bold', color="#FFFFFF", zorder=3)

# Helper function to draw styled cards
def draw_card(x, y, w, h, badge_text, title, bullets, fill_c, border_c, title_c):
    card = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.1,rounding_size=0.15",
                                 facecolor=fill_c, edgecolor=border_c, linewidth=1.5, zorder=2)
    ax.add_patch(card)
    
    # Inner Badge
    badge = patches.FancyBboxPatch((x + 0.15, y + h - 0.32), w - 0.3, 0.25, boxstyle="round,pad=0.03,rounding_size=0.06",
                                  facecolor=border_c, edgecolor="none", zorder=3)
    ax.add_patch(badge)
    ax.text(x + w/2, y + h - 0.20, badge_text.upper(), ha='center', va='center',
            fontsize=7.5, fontweight='bold', color="#FFFFFF", zorder=4)
    
    # Title
    ax.text(x + w/2, y + h - 0.52, title, ha='center', va='center',
            fontsize=10.5, fontweight='bold', color=title_c, zorder=3)
    
    # Separator line
    ax.plot([x + 0.2, x + w - 0.2], [y + h - 0.70, y + h - 0.70], color=border_c, linewidth=0.8, alpha=0.6, zorder=3)
    
    # Bullet points
    for i, b in enumerate(bullets):
        ax.text(x + 0.2, y + h - 0.95 - (i * 0.29), "• " + b, ha='left', va='top',
                fontsize=8.2, color="#1E293B", zorder=3)

# 2A. UI Layer Card
draw_card(0.9, 4.1, 4.1, 3.45,
          "Layer 1: Presentation",
          "UI (Material 3 + ViewBinding)",
          [
              "Login & Register Screen",
              "3-Point Health Pre-Screening",
              "Home Dashboard & Status",
              "Active Emergency Requests Feed",
              "Donor Profile & Material DatePicker"
          ],
          CARD_UI_BG, CARD_UI_BORDER, CARD_UI_TITLE)

# 2B. ViewModel Layer Card
draw_card(5.45, 4.1, 4.1, 3.45,
          "Layer 2: Architecture",
          "ViewModels (MVVM Core)",
          [
              "AuthViewModel (Session & Reset)",
              "RequestsViewModel (Flow/State)",
              "ProfileViewModel (Availability)",
              "Kotlin Coroutines (viewModelScope)",
              "LiveData Observers (Zero UI Lock)"
          ],
          CARD_VM_BG, CARD_VM_BORDER, CARD_VM_TITLE)

# 2C. Domain Engine Card
draw_card(10.0, 4.1, 4.1, 3.45,
          "Layer 3: Clinical Domain",
          "Clinical Logic & Verification",
          [
              "BloodCompatibility Matrix (8 Types)",
              "CooldownUtils (90d Male / 120d Female)",
              "Standardized City Gazetteer",
              "ACID Concurrency Gatekeeper",
              "Real-Time Eligibility Calculator"
          ],
          CARD_ENGINE_BG, CARD_ENGINE_BORDER, CARD_ENGINE_TITLE)

# 3. Repository Layer (Middle Bar)
repo_card = patches.FancyBboxPatch((0.9, 2.7), 13.2, 0.85, boxstyle="round,pad=0.1,rounding_size=0.12",
                                   facecolor=CARD_REPO_BG, edgecolor=CARD_REPO_BORDER, linewidth=1.5, zorder=2)
ax.add_patch(repo_card)
ax.text(1.2, 3.25, "LAYER 4: DATA ACCESS", fontsize=8, fontweight='bold', color=CARD_REPO_TITLE, zorder=3)
ax.text(1.2, 2.95, "FirebaseRepository.kt (Single Source of Truth)", fontsize=11.5, fontweight='bold', color="#0F172A", zorder=3)
ax.text(7.5, 2.95, "• Atomic Write Batches   • ACID Transactions (runTransaction)   • Sub-Document Router",
        fontsize=9, color="#475569", zorder=3)

# 4. Big Cloud Backend Container Box
cloud_box = patches.FancyBboxPatch((0.6, 0.4), 13.8, 1.95, boxstyle="round,pad=0.1,rounding_size=0.2",
                                  facecolor=C_CLOUD_BG, edgecolor=C_CLOUD_BORDER, linewidth=1.5, linestyle="--", zorder=1)
ax.add_patch(cloud_box)

badge_cloud = patches.FancyBboxPatch((0.9, 2.05), 4.2, 0.32, boxstyle="round,pad=0.05,rounding_size=0.08",
                                    facecolor="#166534", edgecolor="#14532D", zorder=2)
ax.add_patch(badge_cloud)
ax.text(3.0, 2.21, "LAYER 5: GOOGLE FIREBASE CLOUD (Free Spark Plan)", ha='center', va='center',
        fontsize=8.2, fontweight='bold', color="#FFFFFF", zorder=3)

# 4A. Firebase Auth
auth_sub = patches.FancyBboxPatch((0.9, 0.6), 4.1, 1.35, boxstyle="round,pad=0.08,rounding_size=0.1",
                                  facecolor="#FFFFFF", edgecolor=CARD_AUTH_BORDER, linewidth=1.2, zorder=2)
ax.add_patch(auth_sub)
ax.text(1.1, 1.68, "Firebase Authentication", fontsize=10, fontweight='bold', color=CARD_AUTH_TITLE, zorder=3)
ax.text(1.1, 1.35, "• User Identity & Credentials Store\n• Self-Service Password Reset Gateway\n• Session Security & State Tokens",
        fontsize=7.8, color="#334155", zorder=3)

# 4B. Cloud Firestore (Public Docs)
fs_pub = patches.FancyBboxPatch((5.45, 0.6), 4.1, 1.35, boxstyle="round,pad=0.08,rounding_size=0.1",
                                facecolor="#FFFFFF", edgecolor="#0284C7", linewidth=1.2, zorder=2)
ax.add_patch(fs_pub)
ax.text(5.65, 1.68, "Cloud Firestore (Public Queries)", fontsize=10, fontweight='bold', color="#0369A1", zorder=3)
ax.text(5.65, 1.35, "• users/{uid}: Name, Blood, City, Age\n• requests/{id}: Hospital, Units, Urgency\n• [PHONE NUMBERS STRIPPED OUT]",
        fontsize=7.8, color="#334155", zorder=3)

# 4C. Cloud Firestore (Private Enclave)
fs_priv = patches.FancyBboxPatch((10.0, 0.6), 4.1, 1.35, boxstyle="round,pad=0.08,rounding_size=0.1",
                                 facecolor=CARD_DB_BG, edgecolor=CARD_DB_BORDER, linewidth=1.4, zorder=2)
ax.add_patch(fs_priv)
ax.text(10.2, 1.68, "Private Enclave (Zero-Leakage)", fontsize=10, fontweight='bold', color=CARD_DB_TITLE, zorder=3)
ax.text(10.2, 1.35, "• users/{uid}/private/contact (Owner only)\n• requests/{id}/private/* (Mutual Accept)\n• donations/{id}: Timestamp Log",
        fontsize=7.8, color="#334155", zorder=3)

# 5. Arrows
def draw_double_arrow(x1, y1, x2, y2, label=""):
    arrow = patches.FancyArrowPatch((x1, y1), (x2, y2),
                                    arrowstyle='<->,head_width=3.5,head_length=4.5',
                                    color='#475569', linewidth=1.3, zorder=4)
    ax.add_patch(arrow)
    if label:
        ax.text((x1+x2)/2, (y1+y2)/2 + 0.12, label, ha='center', va='bottom',
                fontsize=7.5, fontweight='bold', color="#0F172A", zorder=5)

# Horizontal arrows on top
draw_double_arrow(5.0, 5.8, 5.45, 5.8, "LiveData / UI Events")
draw_double_arrow(9.55, 5.8, 10.0, 5.8, "Matching Rules")

# Vertical arrows to Repository
draw_double_arrow(2.95, 4.1, 2.95, 3.55, "Data Request")
draw_double_arrow(7.5, 4.1, 7.5, 3.55, "Coroutines I/O")
draw_double_arrow(12.05, 4.1, 12.05, 3.55, "ACID Validation")

# Vertical arrows from Repository to Firebase
draw_double_arrow(2.95, 2.7, 2.95, 1.95, "Auth SDK")
draw_double_arrow(7.5, 2.7, 7.5, 1.95, "Batch Writes")
draw_double_arrow(12.05, 2.7, 12.05, 1.95, "runTransaction")

plt.tight_layout()
out_img = r"C:\Users\nava6\LifeLink3\LifeLink_System_Architecture.png"
plt.savefig(out_img, dpi=300, bbox_inches='tight', facecolor=fig.get_facecolor(), edgecolor='none')
plt.close()
print("High-res diagram created at:", out_img)

# Also update Slide 8 in LifeLink_MAD_Review1_Presentation.pptx
import pptx
from pptx.util import Inches

prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"
prs = pptx.Presentation(prs_path1)
slide8 = prs.slides[7]

# Remove previous image shape
for s in list(slide8.shapes):
    if s.shape_type == pptx.enum.shapes.MSO_SHAPE_TYPE.PICTURE:
        sp = s._element
        sp.getparent().remove(sp)

# Add new high-res image
slide8.shapes.add_picture(out_img, Inches(0.4), Inches(1.6), Inches(9.2), Inches(5.4))
prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 8 with the new diagram!")
