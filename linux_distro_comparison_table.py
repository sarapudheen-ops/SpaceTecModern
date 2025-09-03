#!/usr/bin/env python3
import matplotlib.pyplot as plt

# Create comparison data
columns = ['Distribution', 'RAM (Idle)', 'Boot Time', 'CPU Idle', 'Disk Space', 'Desktop', 'Best For']
data = [
    ['Ubuntu (Current)', '1.8 GB', '45s', '8%', '25 GB', 'GNOME', 'General use'],
    ['Linux Mint XFCE', '650 MB', '25s', '3%', '15 GB', 'XFCE', 'Older hardware'],
    ['MX Linux', '580 MB', '22s', '2%', '12 GB', 'XFCE', 'Performance'],
    ['Fedora', '1.2 GB', '35s', '5%', '20 GB', 'GNOME', 'Latest features'],
    ['Pop!_OS', '1.4 GB', '38s', '6%', '22 GB', 'GNOME', 'Development'],
    ['Debian 12', '750 MB', '28s', '3%', '13 GB', 'Various', 'Stability'],
    ['Zorin OS Lite', '700 MB', '26s', '3%', '14 GB', 'XFCE', 'Windows users']
]

# Create figure and axis
fig, ax = plt.subplots(figsize=(14, 8))
ax.axis('tight')
ax.axis('off')

# Create table
table = ax.table(cellText=data, colLabels=columns, cellLoc='center', loc='center')

# Style the table
table.auto_set_font_size(False)
table.set_fontsize(10)
table.scale(1.2, 2)

# Color code the header
for i in range(len(columns)):
    table[(0, i)].set_facecolor('#3498db')
    table[(0, i)].set_text_props(weight='bold', color='white')

# Color code rows based on performance
colors = ['#ffcccc', '#ccffcc', '#b3ffb3', '#ffffcc', '#ffe6cc', '#d9ffcc', '#ccffcc']
for i in range(1, len(data) + 1):
    for j in range(len(columns)):
        table[(i, j)].set_facecolor(colors[i-1])

# Add title
plt.title('Linux Distribution Comparison Table\nfor ThinkPad X1 Carbon 2nd Gen', 
          fontsize=16, fontweight='bold', pad=20)

# Add performance notes
notes = """
Performance Rankings (Best to Worst):
1. MX Linux - Fastest boot, lowest resource usage
2. Linux Mint XFCE - Excellent balance of usability and performance
3. Zorin OS Lite - Good for Windows refugees, lightweight
4. Debian 12 - Rock-solid stability, moderate resources
5. Fedora - Cutting edge, moderate resources
6. Pop!_OS - Developer-friendly, moderate resources
7. Ubuntu (Current) - Heaviest resource usage

Key Recommendations:
• For best performance: MX Linux or Linux Mint XFCE
• For stability: Debian 12
• For latest software: Fedora
• For development: Pop!_OS or Fedora
• Coming from Windows: Zorin OS Lite
"""

plt.figtext(0.1, 0.02, notes, fontsize=10, ha='left', 
            bbox=dict(boxstyle='round', facecolor='wheat', alpha=0.8))

plt.tight_layout()
plt.savefig('linux_distro_comparison_table.png', dpi=300, bbox_inches='tight')

print("Comparison table created: linux_distro_comparison_table.png")
