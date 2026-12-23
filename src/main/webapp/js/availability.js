/**
 * Shared AJAX dynamic slot loader for booking and rescheduling.
 */
function initDynamicSlots(config) {
    const dateInput = document.getElementById(config.dateInputId);
    const slotsContainer = document.getElementById(config.slotsContainerId);
    const statusEl = document.getElementById(config.statusId);
    const doctorId = config.doctorId;

    if (!dateInput || !slotsContainer || !doctorId) return;

    const today = new Date();
    const yyyy = today.getFullYear();
    const mm = String(today.getMonth() + 1).padStart(2, '0');
    const dd = String(today.getDate()).padStart(2, '0');
    const minDate = yyyy + '-' + mm + '-' + dd;
    dateInput.setAttribute('min', minDate);
    if (!dateInput.value) {
        dateInput.value = minDate;
    }

    async function loadSlots() {
        const selectedDate = dateInput.value;
        if (!selectedDate) {
            slotsContainer.innerHTML = '<p style="color:#64748b;font-size:0.9rem;">Select a date to view available slots.</p>';
            return;
        }
        if (statusEl) {
            statusEl.textContent = 'Checking real-time availability...';
        }
        slotsContainer.innerHTML = '<p style="color:#64748b;font-size:0.9rem;">Loading slots...</p>';

        try {
            const url = 'availability?doctorId=' + encodeURIComponent(doctorId) + '&date=' + encodeURIComponent(selectedDate);
            const res = await fetch(url, { headers: { 'Accept': 'application/json' } });
            if (!res.ok) throw new Error('Network error');
            const data = await res.json();
            const slots = data.slots || [];

            if (slots.length === 0) {
                slotsContainer.innerHTML = '<div style="padding:1rem;background:#fef2f2;border:1px solid #fecaca;color:#991b1b;border-radius:0.5rem;width:100%;">Doctor is unavailable on this date (holiday or non-working day). Please pick another date.</div>';
                if (statusEl) statusEl.textContent = 'No slots available';
                return;
            }

            let html = '';
            let availCount = 0;
            slots.forEach((slot, idx) => {
                const disabled = !slot.available;
                if (!disabled) availCount++;
                const badge = disabled
                    ? (slot.reason === 'BOOKED' ? ' (Booked)' : slot.reason === 'BLOCKED' ? ' (Blocked)' : ' (Past)')
                    : '';
                const extraStyle = disabled
                    ? 'opacity:0.45;cursor:not-allowed;text-decoration:line-through;background:#f1f5f9;'
                    : '';
                html += '<label class="time-slot-label" style="' + (disabled ? 'cursor:not-allowed;' : '') + '">';
                html += '<input type="radio" name="time" value="' + escapeAttr(slot.value) + '" ' + (disabled ? 'disabled' : (idx === 0 || availCount === 1 ? 'required' : '')) + '>';
                html += '<span class="time-slot-text" style="' + extraStyle + '">' + escapeAttr(slot.time) + badge + '</span>';
                html += '</label>';
            });
            slotsContainer.innerHTML = html;
            if (statusEl) {
                statusEl.textContent = availCount + ' slot(s) available';
            }
        } catch (err) {
            slotsContainer.innerHTML = '<div style="padding:1rem;background:#fef2f2;border:1px solid #fecaca;color:#991b1b;border-radius:0.5rem;width:100%;">Could not load slots. Please try again.</div>';
            if (statusEl) statusEl.textContent = 'Error loading availability';
        }
    }

    function escapeAttr(str) {
        return String(str).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    }

    dateInput.addEventListener('change', loadSlots);
    loadSlots();
}
