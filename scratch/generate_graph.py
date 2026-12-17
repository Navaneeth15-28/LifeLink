import matplotlib.pyplot as plt

# Data for compatibility reach
blood_groups = ['O-', 'O+', 'B-', 'B+', 'A-', 'A+', 'AB-', 'AB+']
reach = [8, 4, 4, 2, 4, 2, 2, 1]  # How many recipient types each donor can give to
colors = ['#DC2626', '#EA580C', '#D97706', '#CA8A04', '#16A34A', '#059669', '#2563EB', '#4F46E5']

fig, ax = plt.subplots(figsize=(6, 3.8), dpi=300)
fig.patch.set_facecolor('#F8FAFC')
ax.set_facecolor('#FFFFFF')

bars = ax.bar(blood_groups, reach, color=colors, width=0.55, edgecolor='#1E293B', linewidth=1)

ax.set_title("Biological Donor Reach by Blood Group\n(LifeLink Compatibility Engine)", fontsize=10, fontweight='bold', color='#0F172A', pad=10)
ax.set_xlabel("Donor Blood Group", fontsize=8.5, fontweight='bold', color='#334155')
ax.set_ylabel("Compatible Recipient Types (Out of 8)", fontsize=8.5, fontweight='bold', color='#334155')
ax.set_ylim(0, 9)
ax.set_yticks(range(0, 9))
ax.grid(axis='y', linestyle='--', alpha=0.5)

# Value labels on top of bars
for bar in bars:
    height = bar.get_height()
    ax.annotate(f'{height}/8',
                xy=(bar.get_x() + bar.get_width() / 2, height),
                xytext=(0, 3),  # 3 points vertical offset
                textcoords="offset points",
                ha='center', va='bottom', fontsize=8, fontweight='bold', color='#0F172A')

plt.tight_layout()
chart_path = r"C:\Users\nava6\LifeLink3\compatibility_graph.png"
plt.savefig(chart_path, dpi=300, facecolor=fig.get_facecolor(), edgecolor='none')
plt.close()
print("Generated compatibility graph successfully at", chart_path)
