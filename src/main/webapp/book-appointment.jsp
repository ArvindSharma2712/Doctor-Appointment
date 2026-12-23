<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.model.User" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    Doctor doctor = (Doctor) request.getAttribute("doctor");
    if (doctor == null) {
        response.sendRedirect("dashboard");
        return;
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Book Appointment - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <style>
        /* Mock Payment Gateway CSS */
        .payment-modal-overlay {
            position: fixed; top: 0; left: 0; width: 100%; height: 100%;
            background: rgba(15, 23, 42, 0.6); backdrop-filter: blur(4px);
            display: none; justify-content: center; align-items: center; z-index: 1000;
            opacity: 0; transition: opacity 0.3s ease;
        }
        .payment-modal-overlay.active { display: flex; opacity: 1; }
        .payment-modal {
            background: white; border-radius: 1.5rem; width: 90%; max-width: 400px;
            box-shadow: 0 25px 50px -12px rgba(0,0,0,0.25); overflow: hidden;
            transform: translateY(20px); transition: transform 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275);
        }
        .payment-modal-overlay.active .payment-modal { transform: translateY(0); }
        .payment-header {
            background: #f8fafc; padding: 1.25rem 1.5rem; border-bottom: 1px solid #e2e8f0;
            display: flex; justify-content: space-between; align-items: center;
        }
        .payment-header h3 { margin: 0; font-size: 1.1rem; color: #0f172a; font-weight: 600; display: flex; align-items: center; gap: 0.5rem; }
        .close-modal { background: none; border: none; font-size: 1.5rem; cursor: pointer; color: #64748b; line-height: 1; }
        .payment-body { padding: 2rem 1.5rem; text-align: center; }
        .payment-amount { font-size: 2.5rem; font-weight: 700; color: #0f172a; margin-bottom: 0.5rem; }
        .payment-subtitle { color: #64748b; font-size: 0.9rem; margin-bottom: 1.5rem; }
        .qr-wrapper {
            background: #ffffff; padding: 1rem; border-radius: 1rem; display: inline-block;
            box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
            border: 1px solid #e2e8f0; margin-bottom: 1.5rem;
        }
        .qr-wrapper img { display: block; border-radius: 0.5rem; }
        .payment-methods {
            display: flex; gap: 0.5rem; justify-content: center; margin-bottom: 1.5rem;
        }
        .pm-badge {
            background: #f1f5f9; color: #475569; padding: 0.25rem 0.75rem;
            border-radius: 999px; font-size: 0.75rem; font-weight: 500; border: 1px solid #e2e8f0;
        }
        .payment-footer { padding: 1.25rem 1.5rem; border-top: 1px solid #e2e8f0; background: #f8fafc; }
        .btn-simulate {
            background: #5f6FFF; color: white; border: none; padding: 0.875rem 1.5rem;
            border-radius: 0.75rem; font-weight: 500; width: 100%; cursor: pointer;
            transition: all 0.2s; font-size: 1rem; display: flex; justify-content: center; align-items: center; gap: 0.5rem;
        }
        .btn-simulate:hover { background: #4f5de0; transform: translateY(-1px); }
        
        .loader {
            border: 3px solid #f1f5f9; border-top: 3px solid #5f6FFF;
            border-radius: 50%; width: 48px; height: 48px; animation: spin 1s linear infinite;
            margin: 0 auto 1.5rem;
        }
        @keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
        
        .success-checkmark {
            width: 64px; height: 64px; background: #10b981; border-radius: 50%;
            display: flex; justify-content: center; align-items: center; margin: 0 auto 1.5rem;
            color: white; animation: scaleIn 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
        }
        @keyframes scaleIn { 0% { transform: scale(0); } 100% { transform: scale(1); } }
        
        /* Views */
        #view-processing, #view-success { display: none; }
    </style>
</head>
<body>
    <nav class="navbar">
        <a href="dashboard" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links">
            <a href="dashboard" class="btn-outline">Dashboard</a>
        </div>
    </nav>

    <div class="container">
        <div class="booking-container">
            <!-- Doctor Details -->
            <div style="flex: 1;">
                <div class="doctor-profile-card">
                    <div class="doctor-profile-img">
                        <img src="<%= doctor.getImage() != null && doctor.getImage().startsWith("data:image") ? doctor.getImage() : "images/" + doctor.getImage() %>" alt="<%= doctor.getName() %>">
                    </div>
                    <div class="doctor-profile-details">
                        <h2><%= doctor.getName() %> <img src="images/verified_icon.svg" width="20" alt="Verified"></h2>
                        <div class="degree">
                            <%= SecurityUtil.escapeHtml(doctor.getDegree()) %> - <%= SecurityUtil.escapeHtml(SpecializationCatalog.getMedicalName(doctor.getSpeciality())) %>
                            <span style="color:var(--primary-color);font-weight:500;">(<%= SecurityUtil.escapeHtml(SpecializationCatalog.getCommonName(doctor.getSpeciality())) %>)</span>
                            <span class="experience-badge"><%= SecurityUtil.escapeHtml(doctor.getExperience()) %></span>
                        </div>
                        
                        <div class="about-section">
                            <h4>About <img src="images/info_icon.svg" width="15" alt="Info"></h4>
                            <p><%= doctor.getAbout() %></p>
                        </div>

                        <div class="fees-section">
                            Appointment fee: <span class="fees-amount">$<%= doctor.getFees() %></span>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Booking Form -->
            <div style="flex: 1;">
                <div class="booking-form-card">
                    <h3>Book an Appointment</h3>
                    <% if(request.getAttribute("error") != null) { %>
                        <div class="alert alert-error"><%= SecurityUtil.escapeHtml((String) request.getAttribute("error")) %></div>
                    <% } %>
                    
                    <form action="bookAppointment" method="POST">
                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(SecurityUtil.getCsrfToken(request)) %>">
                        <input type="hidden" name="doctorId" value="<%= SecurityUtil.escapeHtml(doctor.getId()) %>">
                        
                        <div class="form-group" style="margin-top: 1.5rem;">
                            <label>Consultation Type</label>
                            <div style="display: flex; gap: 1rem;">
                                <label class="time-slot-label" style="flex: 1;">
                                    <input type="radio" name="consultationType" value="OFFLINE" checked>
                                    <span class="time-slot-text" style="width: 100%; text-align: center;">In-Clinic Visit</span>
                                </label>
                                <label class="time-slot-label" style="flex: 1;">
                                    <input type="radio" name="consultationType" value="ONLINE">
                                    <span class="time-slot-text" style="width: 100%; text-align: center;">Online Consultation</span>
                                </label>
                            </div>
                        </div>

                        <div class="form-group">
                            <label>Select Date</label>
                            <input type="date" name="date" required id="appointmentDate">
                        </div>

                        <div class="form-group">
                            <div style="display: flex; justify-content: space-between; align-items: center;">
                                <label style="margin-bottom: 0;">Select Time Slot</label>
                                <span id="slotStatus" style="font-size: 0.85rem; color: var(--primary-color); font-weight: 500;"></span>
                            </div>
                            <div class="time-slots" id="timeSlotsContainer">
                                <p style="color: #64748b; font-size: 0.9rem;">Select a date to view available slots.</p>
                            </div>
                        </div>

                        <div class="form-group">
                            <label>Reason / Symptoms (optional)</label>
                            <input type="text" name="reason" maxlength="255" placeholder="Brief reason for visit">
                        </div>

                        <button type="button" id="payOnlineBtn" class="btn-primary" style="width: 100%; padding: 1rem; font-size: 1rem; display: flex; justify-content: center; align-items: center; gap: 0.5rem;">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="20" height="14" rx="2" ry="2"></rect><line x1="2" y1="10" x2="22" y2="10"></line></svg>
                            Pay Online & Book
                        </button>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <script src="js/availability.js"></script>
    <script>
        initDynamicSlots({
            doctorId: '<%= SecurityUtil.escapeHtml(doctor.getId()) %>',
            dateInputId: 'appointmentDate',
            slotsContainerId: 'timeSlotsContainer',
            statusId: 'slotStatus'
        });
    </script>

    <!-- Payment Gateway Modal -->
    <div class="payment-modal-overlay" id="paymentOverlay">
        <div class="payment-modal">
            <div class="payment-header">
                <h3><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#5f6FFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect><path d="M7 11V7a5 5 0 0 1 10 0v4"></path></svg> Secure Payment</h3>
                <button class="close-modal" id="closePaymentModal">&times;</button>
            </div>
            
            <div class="payment-body" id="view-qr">
                <div class="payment-amount">$<%= doctor.getFees() %></div>
                <div class="payment-subtitle">Scan QR code with any UPI app to pay</div>
                
                <div class="qr-wrapper">
                    <img src="images/gpay_qr.png" alt="Arvind Sharma UPI QR Code" style="max-width: 100%; height: auto; max-height: 280px; object-fit: contain;">
                </div>
                
                <div class="payment-methods">
                    <span class="pm-badge">GPay</span>
                    <span class="pm-badge">PhonePe</span>
                    <span class="pm-badge">Paytm</span>
                    <span class="pm-badge">Card</span>
                </div>
            </div>
            
            <div class="payment-body" id="view-processing">
                <div class="loader"></div>
                <h3 style="color: #0f172a; margin-bottom: 0.5rem;">Processing Payment...</h3>
                <p style="color: #64748b; font-size: 0.9rem;">Please do not close this window</p>
            </div>
            
            <div class="payment-body" id="view-success">
                <div class="success-checkmark">
                    <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                </div>
                <h3 style="color: #10b981; margin-bottom: 0.5rem; font-size: 1.5rem;">Payment Successful!</h3>
                <p style="color: #64748b; font-size: 0.95rem;">Confirming your appointment...</p>
            </div>

            <div class="payment-footer" id="paymentFooter">
                <button type="button" class="btn-simulate" id="simulatePaymentBtn">
                    Simulate Payment Completion
                </button>
            </div>
        </div>
    </div>

    <script>
        const payBtn = document.getElementById('payOnlineBtn');
        const modal = document.getElementById('paymentOverlay');
        const closeBtn = document.getElementById('closePaymentModal');
        const simulateBtn = document.getElementById('simulatePaymentBtn');
        const bookingForm = document.querySelector('form[action="bookAppointment"]');
        
        const viewQr = document.getElementById('view-qr');
        const viewProcessing = document.getElementById('view-processing');
        const viewSuccess = document.getElementById('view-success');
        const paymentFooter = document.getElementById('paymentFooter');

        payBtn.addEventListener('click', (e) => {
            // Check HTML5 form validation first
            if (!bookingForm.checkValidity()) {
                bookingForm.reportValidity();
                return;
            }
            // Show modal
            modal.style.display = 'flex';
            // slight delay to trigger CSS transition
            setTimeout(() => modal.classList.add('active'), 10);
            
            // Reset views
            viewQr.style.display = 'block';
            viewProcessing.style.display = 'none';
            viewSuccess.style.display = 'none';
            paymentFooter.style.display = 'block';
            closeBtn.style.display = 'block';
        });

        closeBtn.addEventListener('click', () => {
            modal.classList.remove('active');
            setTimeout(() => modal.style.display = 'none', 300);
        });

        simulateBtn.addEventListener('click', () => {
            // Switch to processing view
            viewQr.style.display = 'none';
            paymentFooter.style.display = 'none';
            closeBtn.style.display = 'none'; // hide close button during processing
            viewProcessing.style.display = 'block';
            
            // Simulate 2 second processing time
            setTimeout(() => {
                viewProcessing.style.display = 'none';
                viewSuccess.style.display = 'block';
                
                // Submit form after showing success for 1.5 seconds
                setTimeout(() => {
                    bookingForm.submit();
                }, 1500);
                
            }, 2000);
        });
    </script>
</body>
</html>
