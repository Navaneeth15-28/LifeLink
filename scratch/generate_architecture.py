import matplotlib.pyplot as plt
import matplotlib.patches as patches
import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

# Create matplotlib figure for high-res system architecture diagram
fig, ax = plt.subplots(figsize=(14, 8), dpi=300)
ax.set_xlim(0, 14)
ax.set_ylim(0, 8)
ax.axis('off')

# Color definitions
BG_COLOR = "#F8FAFC"
fig.patch.set_facecolor(BG_COLOR)

C_UI = "#E0F2FE"       # Light Sky Blue
C_UI_BORDER = "#0284C7"
C_VM = "#EDE9FE"       # Light Purple
C_VM_BORDER = "#7C3AED"
C_LOGIC = "#FEF3C7"    # Warm Amber
C_LOGIC_BORDER = "#D97706"
C_REPO = "#FCE7F3"     # Soft Rose
C_REPO_BORDER = "#DB2777"
C_CLOUD = "#DCFCE7"    # Soft Mint Green
C_CLOUD_BORDER = "#16A34A"
C_PRIVACY = "#FEE2E2"  # Alert / Privacy Red
C_PRIVACY_BORDER = "#DC2626"

def draw_box(x, y, w, h, title, items, fill_col, border_col, title_col="#0F172A"):
    # Rounded box
    box = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.1,rounding_size=0.15",
                                facecolor=fill_col, edgecolor=border_col, linewidth=1.5, zorder=2)
    ax.add_patch(box)
    # Title
    ax.text(x + w/2, y + h - 0.28, title, ha='center', va='top', fontsize=11, fontweight='bold', color=title_col, zorder=3)
    # Line under title
    ax.plot([x + 0.2, x + w - 0.2], [y + h - 0.42, y + h - 0.42], color=border_col, linewidth=0.8, zorder=3)
    # Content items
    for idx, item in enumerate(items):
        ax.text(x + 0.2, y + h - 0.65 - (idx * 0.28), "• " + item, ha='left', va='top', fontsize=8.5, color="#334155", zorder=3)

# 1. UI Layer
draw_box(0.5, 4.6, 3.8, 2.9, "1. Presentation Layer (UI)", [
    "Material 3 Views + ViewBinding",
    "Login & Register (3-Point Health Checks)",
    "Home Dashboard (Eligibility & Availability)",
    "Emergency Blood Requests Feed",
    "Profile & Material DatePicker"
], C_UI, C_UI_BORDER, "#0369A1")

# 2. ViewModel Layer
draw_box(4.9, 4.6, 4.2, 2.9, "2. Architecture Layer (MVVM)", [
    "AuthViewModel (Session & Pass Reset)",
    "RequestsViewModel (Flow / LiveData)",
    "ProfileViewModel (State Management)",
    "Kotlin Coroutines (Async IO)",
    "UI Lifecycle & Configuration Safety"
], C_VM, C_VM_BORDER, "#6D28D9")

# 3. Domain Logic Engine Layer
draw_box(9.7, 4.6, 3.8, 2.9, "3. Clinical Logic Engine", [
    "BloodCompatibility Matrix (8 Groups)",
    "CooldownUtils (90d Male / 120d Female)",
    "Fixed City Gazetteer (Bengaluru, etc.)",
    "ACID Transaction Concurrency Control",
    "Pre-Donation Eligibility Calculator"
], C_LOGIC, C_LOGIC_BORDER, "#B45309")

# 4. Data Layer (Repository)
draw_box(0.5, 0.5, 4.2, 3.2, "4. Data Access Layer (Repository)", [
    "FirebaseRepository (Single Source of Truth)",
    "Atomic Write Batches (Users + Contacts)",
    "ACID Firestore RunTransaction (Accept)",
    "Sub-Document Routing Engine",
    "Zero-Leakage Memory Mapping"
], C_REPO, C_REPO_BORDER, "#BE185D")

# 5. Cloud Backend & Privacy Architecture
# Enclosing container for Firebase
cloud_container = patches.FancyBboxPatch((5.3, 0.4), 8.2, 3.4, boxstyle="round,pad=0.15,rounding_size=0.2",
                                         facecolor="#F0FDF4", edgecolor="#15803D", linewidth=1.5, linestyle="--", zorder=1)
ax.add_patch(cloud_container)
ax.text(9.4, 3.65, "Google Firebase Cloud Backend (Free Spark Plan)", ha='center', va='center', fontsize=11, fontweight='bold', color="#166534")

# Inside Firebase: Auth + Public Data + Private Enclave
draw_box(5.6, 0.7, 3.6, 2.6, "Firebase Authentication", [
    "Encrypted Credentials Store",
    "Email & Password Provider",
    "Password Reset Email Gateway",
    "Token Verification & Session"
], "#FFFFFF", "#16A34A", "#15803D")

draw_box(9.6, 0.7, 3.6, 2.6, "Cloud Firestore (Partitioned)", [
    "users/{uid} (Public: Name, Blood, Age)",
    "users/{uid}/private/contact (Phone)",
    "requests/{id} (Pending / Accepted)",
    "requests/.../private/* (Mutual Phone)",
    "donations/{id} (Donation History)"
], C_PRIVACY, C_PRIVACY_BORDER, "#991B1B")

# Connecting Arrows
def draw_arrow(x1, y1, x2, y2, label=""):
    arrow = patches.FancyArrowPatch((x1, y1), (x2, y2),
                                    arrowstyle='<->,head_width=4,head_length=5',
                                    color='#475569', linewidth=1.5, zorder=4)
    ax.add_patch(arrow)
    if label:
        ax.text((x1+x2)/2, (y1+y2)/2 + 0.15, label, ha='center', va='bottom', fontsize=8, fontweight='bold', color="#1E293B", zorder=5)

# Horizontal top connections
draw_arrow(4.3, 6.0, 4.9, 6.0, "Events / State")
draw_arrow(9.1, 6.0, 9.7, 6.0, "Clinical Queries")

# Vertical top-to-bottom connections
draw_arrow(2.4, 4.6, 2.4, 3.7, "Data Request")
draw_arrow(7.0, 4.6, 7.0, 3.7, "Auth Token")
draw_arrow(11.6, 4.6, 11.6, 3.7, "DB Transactions")

# Repository to Firebase
draw_arrow(4.7, 2.0, 5.6, 2.0, "Auth API")
draw_arrow(4.7, 1.2, 9.6, 1.2, "Atomic Batches / Queries")

plt.tight_layout()
img_path = r"C:\Users\nava6\LifeLink3\system_architecture.png"
plt.savefig(img_path, dpi=300, bbox_inches='tight', facecolor=fig.get_facecolor(), edgecolor='none')
plt.close()
print(f"Generated high-res architecture diagram at {img_path}")

# Now embed into Slide 8 of presentation
prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"
prs = pptx.Presentation(prs_path1)
slide8 = prs.slides[7]

# Remove previous shapes except title and slide number
shapes_to_remove = []
for idx, shape in enumerate(slide8.shapes):
    if idx != 0 and shape.name != "Google Shape;161;p19": # keep title and page num
        if not (shape.has_text_frame and shape.text.strip() == "1"):
            shapes_to_remove.append(shape)

for s in shapes_to_remove:
    sp = s._element
    sp.getparent().remove(sp)

# Add the generated high-resolution diagram image to Slide 8
left = Inches(0.5)
top = Inches(1.8)
width = Inches(9.0)
height = Inches(5.1)
slide8.shapes.add_picture(img_path, left, top, width, height)

prs.save(prs_path1)
prs.save(prs_path2)
print("Successfully inserted diagram into Slide 8 of LifeLink_MAD_Review1_Presentation.pptx")
