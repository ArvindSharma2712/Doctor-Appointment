(function () {
    function escapeHtml(s) {
        return String(s || '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    window.initNotificationBell = function (opts) {
        const btn = document.getElementById('notifBellBtn');
        const badge = document.getElementById('notifBadge');
        const panel = document.getElementById('notifDropdownPanel');
        const list = document.getElementById('notifList');
        const markAllBtn = document.getElementById('notifMarkAllBtn');
        if (!btn || !panel || !list) return;

        const role = opts.role || '';
        const csrfToken = opts.csrfToken || '';

        async function fetchNotifications() {
            try {
                const res = await fetch('notifications?role=' + encodeURIComponent(role), {
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) return;
                const data = await res.json();
                updateBadge(data.unreadCount || 0);
                renderList(data.notifications || []);
            } catch (ignored) {}
        }

        function updateBadge(count) {
            if (!badge) return;
            if (count > 0) {
                badge.textContent = count > 99 ? '99+' : String(count);
                badge.style.display = 'inline-flex';
            } else {
                badge.style.display = 'none';
            }
        }

        function renderList(items) {
            if (!items.length) {
                list.innerHTML = '<div style="padding:1rem;text-align:center;color:#9ca3af;font-size:0.85rem;">No notifications yet.</div>';
                return;
            }
            list.innerHTML = items.map(n => {
                const bg = n.read ? '#ffffff' : '#f0f4ff';
                const pdfLink = (n.type === 'PRESCRIPTION' && n.referenceId && role === 'PATIENT')
                    ? '<div style="margin-top:0.4rem;"><a href="prescription?action=pdf&id=' + encodeURIComponent(n.referenceId) + '" class="notif-pdf-link" data-id="' + n.id + '" style="display:inline-block;padding:0.2rem 0.65rem;background:#5f6fff;color:#fff;border-radius:999px;font-size:0.72rem;text-decoration:none;font-weight:500;">Download Prescription PDF</a></div>'
                    : '';
                return '<div data-id="' + n.id + '" class="notif-item" style="padding:0.75rem 1rem;border-bottom:1px solid #f1f5f9;background:' + bg + ';cursor:pointer;">' +
                    '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.2rem;">' +
                    '<strong style="font-size:0.85rem;color:#1f2937;">' + escapeHtml(n.title) + '</strong>' +
                    (n.read ? '' : '<span style="width:8px;height:8px;border-radius:50%;background:#5f6fff;display:inline-block;"></span>') +
                    '</div>' +
                    '<div style="font-size:0.8rem;color:#4b5563;line-height:1.4;">' + escapeHtml(n.message) + '</div>' +
                    pdfLink +
                    '<div style="font-size:0.7rem;color:#9ca3af;margin-top:0.25rem;">' + escapeHtml(n.createdAt) + '</div>' +
                    '</div>';
            }).join('');

            list.querySelectorAll('.notif-pdf-link').forEach(link => {
                link.addEventListener('click', (e) => {
                    e.stopPropagation();
                    const id = link.getAttribute('data-id');
                    fetch('notifications', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-Token': csrfToken
                        },
                        body: 'action=markRead&role=' + encodeURIComponent(role) + '&id=' + encodeURIComponent(id)
                    });
                });
            });

            list.querySelectorAll('.notif-item').forEach(el => {
                el.addEventListener('click', async () => {
                    const id = el.getAttribute('data-id');
                    await fetch('notifications', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-Token': csrfToken
                        },
                        body: 'action=markRead&role=' + encodeURIComponent(role) + '&id=' + encodeURIComponent(id)
                    });
                    fetchNotifications();
                });
            });
        }

        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const isOpen = panel.style.display === 'block';
            panel.style.display = isOpen ? 'none' : 'block';
            if (!isOpen) fetchNotifications();
        });

        document.addEventListener('click', (e) => {
            if (!panel.contains(e.target) && !btn.contains(e.target)) {
                panel.style.display = 'none';
            }
        });

        if (markAllBtn) {
            markAllBtn.addEventListener('click', async (e) => {
                e.stopPropagation();
                await fetch('notifications', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded',
                        'X-CSRF-Token': csrfToken
                    },
                    body: 'action=markAllRead&role=' + encodeURIComponent(role)
                });
                fetchNotifications();
            });
        }

        fetchNotifications();
        setInterval(fetchNotifications, 45000);
    };
})();
