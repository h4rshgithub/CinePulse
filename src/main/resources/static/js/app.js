// State & Configuration
const API_BASE = "http://localhost:8080/api";
let isMockMode = false; // Default to Live Spring Boot

// --- 1. EXTRACT OAUTH REDIRECT QUERY PARAMS ---
const urlParams = new URLSearchParams(window.location.search);
const redirectToken = urlParams.get("token");
const redirectEmail = urlParams.get("email");

if (redirectToken) {
    localStorage.setItem("jwt_token", redirectToken);
    if (redirectEmail) {
        localStorage.setItem("user_email", redirectEmail);
    }
    // Clean ?token=...&email=... from address bar without page reload
    window.history.replaceState({}, document.title, window.location.pathname);
}

let jwtToken = localStorage.getItem("jwt_token") || "";

// Authentic Movie Catalog with Real Posters
const SEED_MOVIES = [
    {
        id: 1,
        title: "Inception",
        genre: "Sci-Fi / Action",
        durationMins: 148,
        language: "English, Hindi",
        posterUrl: "https://m.media-amazon.com/images/M/MV5BMjAxMzY3NjcxNF5BMl5BanBnXkFtZTcwNTI5OTM0Mw@@._V1_FMjpg_UX1000_.jpg"
    },
    {
        id: 2,
        title: "Interstellar",
        genre: "Sci-Fi / Adventure",
        durationMins: 169,
        language: "English",
        posterUrl: "https://m.media-amazon.com/images/M/MV5BYzdjMDAxZGItMjI2My00ODA1LTlkNzItOWFjMDU5ZDJlYWY3XkEyXkFqcGc@._V1_FMjpg_UX1000_.jpg"
    },
    {
        id: 3,
        title: "The Dark Knight",
        genre: "Action / Crime",
        durationMins: 152,
        language: "English, Hindi",
        posterUrl: "https://m.media-amazon.com/images/M/MV5BMTMxNTMwODM0NF5BMl5BanBnXkFtZTcwODAyMTk2Mw@@._V1_FMjpg_UX1000_.jpg"
    },
    {
        id: 4,
        title: "Oppenheimer",
        genre: "Biography / Drama",
        durationMins: 180,
        language: "English, Hindi",
        posterUrl: "https://m.media-amazon.com/images/M/MV5BN2JkMDc5MGQtZjc3YS00Zjc5LThmMDQtODQ1ZTZkM2ZiMDg0XkEyXkFqcGc@._V1_FMjpg_UX1000_.jpg"
    }
];

const SEED_SHOWS = [
    { id: 1, time: "10:30 AM", theatre: "PVR Forum", audi: "Audi 1" },
    { id: 2, time: "02:15 PM", theatre: "PVR Forum", audi: "Audi 1" },
    { id: 3, time: "06:45 PM", theatre: "INOX Megaplex", audi: "IMAX Screen" },
    { id: 4, time: "10:00 PM", theatre: "Cinepolis VIP", audi: "Screen 3" }
];

let allMovies = [];
let currentMovie = null;
let currentShow = null;
let selectedSeats = new Set();
const SEAT_PRICE = 250;

window.addEventListener("DOMContentLoaded", () => {
    fetchMovies();
    updateAuthUI();
});

// Toggle between Live backend and local offline fallback
function toggleApiMode() {
    isMockMode = !isMockMode;
    const btn = document.getElementById("apiToggleBtn");
    if (btn) {
        btn.innerText = isMockMode ? "Data Source: Mock Offline" : "Data Source: Spring Boot Live";
    }
    fetchMovies();
}

async function fetchMovies() {
    const container = document.getElementById("moviesContainer");
    if (!container) return;
    container.innerHTML = `<div style="grid-column: 1/-1; text-align: center; color: var(--muted-text); padding: 40px;">Loading movie schedules...</div>`;

    if (!isMockMode) {
        try {
            const res = await fetch(`${API_BASE}/movies`);
            if (res.ok) {
                const data = await res.json();
                if (Array.isArray(data) && data.length > 0) {
                    allMovies = data;
                    renderMovies(allMovies);
                    return;
                }
            }
        } catch (e) {
            console.warn("Spring Boot backend offline or empty. Displaying seed movies.");
        }
    }

    allMovies = SEED_MOVIES;
    renderMovies(allMovies);
}

function renderMovies(movies) {
    const container = document.getElementById("moviesContainer");
    if (!container) return;
    container.innerHTML = movies.map(m => `
    <div class="movie-card ${currentMovie && currentMovie.id === m.id ? 'selected' : ''}" onclick="selectMovie(${m.id})">
      <div class="poster-holder">
        <span class="card-badge">${m.language || 'English'}</span>
        <img src="${m.posterUrl || 'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?auto=format&fit=crop&w=500&q=80'}" alt="${m.title}">
      </div>
      <div class="movie-details">
        <div>
          <h4>${m.title}</h4>
          <div class="meta">${m.genre || 'Feature'} • ${m.durationMins || 150}m</div>
        </div>
        <button class="btn btn-secondary" style="width: 100%;">Select Showtimes</button>
      </div>
    </div>
  `).join("");
}

function filterGenre(genre, btn) {
    document.querySelectorAll(".filter-pill").forEach(el => el.classList.remove("active"));
    btn.classList.add("active");

    if (genre === "ALL") {
        renderMovies(allMovies);
    } else {
        const filtered = allMovies.filter(m => (m.genre || '').toLowerCase().includes(genre.toLowerCase()));
        renderMovies(filtered);
    }
}

function quickSelectMovie(id) {
    selectMovie(id);
}

function selectMovie(id) {
    currentMovie = allMovies.find(m => m.id === id) || allMovies[0];
    renderMovies(allMovies);

    const consoleSection = document.getElementById("seatMatrixSection");
    if (!consoleSection) return;
    consoleSection.style.display = "block";
    document.getElementById("selectedMovieTitle").innerText = currentMovie.title;
    document.getElementById("selectedMovieSub").innerText = `${currentMovie.genre || 'Action'} • ${currentMovie.durationMins || 150}m • Dolby Atmos 7.1`;

    renderShows();
    consoleSection.scrollIntoView({ behavior: 'smooth' });
}

function closeSeatMatrix() {
    const section = document.getElementById("seatMatrixSection");
    if (section) section.style.display = "none";
    currentMovie = null;
    currentShow = null;
    selectedSeats.clear();
    updateCheckoutBar();
}

function renderShows() {
    const container = document.getElementById("showsList");
    if (!container) return;
    container.innerHTML = SEED_SHOWS.map((s, idx) => `
    <div class="show-pill ${idx === 0 ? 'active' : ''}" onclick="selectShow(${s.id}, this)">
      <strong>${s.time}</strong>
      <span>${s.theatre} • ${s.audi}</span>
    </div>
  `).join("");

    selectShow(SEED_SHOWS[0].id);
}

function selectShow(id, elem) {
    currentShow = SEED_SHOWS.find(s => s.id === id) || SEED_SHOWS[0];
    if (elem) {
        document.querySelectorAll(".show-pill").forEach(el => el.classList.remove("active"));
        elem.classList.add("active");
    }
    selectedSeats.clear();
    renderSeats();
    updateCheckoutBar();
}

function renderSeats() {
    const grid = document.getElementById("seatGrid");
    if (!grid) return;
    const rows = ['A', 'B', 'C', 'D', 'E'];
    const cols = 5; // Matches the 5 seats per row in MySQL
    const bookedSet = new Set(['A-3', 'A-4', 'B-7', 'C-2', 'D-5']);

    grid.innerHTML = rows.map(r => `
    <div class="seat-row">
      <span class="row-label">${r}</span>
      ${Array.from({ length: cols }, (_, i) => {
        const seatId = `${r}-${i + 1}`;
        const isBooked = bookedSet.has(seatId);
        const isSelected = selectedSeats.has(seatId);
        return `
          <button 
            type="button"
            class="seat-btn ${isBooked ? 'booked' : ''} ${isSelected ? 'selected' : ''}"
            onclick="toggleSeat('${seatId}', ${isBooked})"
            title="${r}${i + 1}">
            ${i + 1}
          </button>
        `;
    }).join("")}
      <span class="row-label">${r}</span>
    </div>
  `).join("");
}

function toggleSeat(seatId, isBooked) {
    if (isBooked) return;
    if (selectedSeats.has(seatId)) {
        selectedSeats.delete(seatId);
    } else {
        if (selectedSeats.size >= 6) {
            alert("Maximum 6 seats permitted per transaction.");
            return;
        }
        selectedSeats.add(seatId);
    }
    renderSeats();
    updateCheckoutBar();
}

function updateCheckoutBar() {
    const count = selectedSeats.size;
    const total = count * SEAT_PRICE;
    const btn = document.getElementById("btnProceedCheckout");

    if (count > 0) {
        document.getElementById("selectedSeatsLabel").innerText = `${count} Seat(s) Selected: [ ${Array.from(selectedSeats).join(", ")} ]`;
        document.getElementById("selectedTierLabel").innerText = `Prime Seating • Total ₹${total}`;
        document.getElementById("totalAmount").innerText = `₹${total.toFixed(2)}`;
        if (btn) btn.removeAttribute("disabled");
    } else {
        document.getElementById("selectedSeatsLabel").innerText = "No seats selected";
        document.getElementById("selectedTierLabel").innerText = "Click on open seats in the grid above";
        document.getElementById("totalAmount").innerText = "₹0.00";
        if (btn) btn.setAttribute("disabled", "true");
    }
}

function openCheckoutModal() {
    if (selectedSeats.size === 0) return;
    document.getElementById("modalMovieName").innerText = currentMovie ? currentMovie.title : "-";
    document.getElementById("modalCinemaName").innerText = currentShow ? `${currentShow.theatre} (${currentShow.time})` : "-";
    document.getElementById("modalSeatList").innerText = Array.from(selectedSeats).join(", ");
    document.getElementById("modalTotalPayable").innerText = `₹${(selectedSeats.size * SEAT_PRICE).toFixed(2)}`;
    document.getElementById("checkoutModal").classList.add("open");
}

function closeModal(id) {
    const el = document.getElementById(id);
    if (el) el.classList.remove("open");
}

async function executeBooking() {
    // 1. Always pull latest token from localStorage
    const currentToken = localStorage.getItem("jwt_token");

    if (!currentToken || currentToken === "demo_signed_jwt_token") {
        alert("Please sign in with Google or your account before booking.");
        openAuthModal();
        return;
    }

    const rowMap = { 'A': 0, 'B': 1, 'C': 2, 'D': 3, 'E': 4 };
    const numericSeatIds = Array.from(selectedSeats).map(s => {
        const parts = s.split('-');
        const rowChar = parts[0].toUpperCase();
        const colNum = parseInt(parts[1], 10);
        const rowIndex = rowMap[rowChar] !== undefined ? rowMap[rowChar] : 0;
        return (rowIndex * 5) + colNum;
    });
    try {
        // 2. Request seat lock & Razorpay order
        const initiateRes = await fetch(`${API_BASE}/bookings/initiate`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": `Bearer ${currentToken}`
            },
            body: JSON.stringify({
                showId: currentShow ? currentShow.id : 1,
                seatIds: numericSeatIds
            })
        });

        // 3. Handle expired or missing session
        if (initiateRes.status === 401) {
            alert("Your session has expired. Please sign in again.");
            logout();
            return;
        }

        if (!initiateRes.ok) {
            const err = await initiateRes.json().catch(() => ({}));
            alert(err.message || "Failed to initiate booking. Seat may be unavailable.");
            return;
        }

        const orderData = await initiateRes.json();
        closeModal("checkoutModal");

        // 4. Launch Razorpay Standard Checkout
        const options = {
            key: orderData.razorpayKeyId,
            amount: orderData.amount * 100, // in paise
            currency: "INR",
            name: "CinePulse Cinemas",
            description: "Movie Ticket Reservation",
            order_id: orderData.razorpayOrderId,
            prefill: {
                email: localStorage.getItem("user_email") || "user@example.com",
                contact: "9876543210"
            },
            theme: {
                color: "#0b0d1a"
            },
            handler: async function (response) {
                // 5. Send payment verification to backend
                const verifyRes = await fetch(`${API_BASE}/bookings/verify-payment`, {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json",
                        "Authorization": `Bearer ${currentToken}`
                    },
                    body: JSON.stringify({
                        bookingId: orderData.bookingId,
                        razorpayOrderId: response.razorpay_order_id,
                        razorpayPaymentId: response.razorpay_payment_id,
                        razorpaySignature: response.razorpay_signature
                    })
                });

                if (verifyRes.ok) {
                    const finalBooking = await verifyRes.json();
                    showConfirmation(finalBooking);
                } else {
                    alert("Payment signature verification failed. Please contact support.");
                }
            },
            modal: {
                ondismiss: function () {
                    alert("Payment window closed. Booking was not completed.");
                }
            }
        };

        const rzp = new Razorpay(options);
        rzp.open();

    } catch (err) {
        console.error("Booking error details:", err);
        alert("Booking error: " + (err.message || err));
    }
}

function showConfirmation(ref) {
    closeModal("checkoutModal");
    document.getElementById("ticketRef").innerText = ref;
    document.getElementById("confirmationModal").classList.add("open");
}

function resetFlow() {
    closeModal("confirmationModal");
    closeSeatMatrix();
}

function openAuthModal() {
    document.getElementById("authModal").classList.add("open");
}

function loginWithGoogle() {
    window.location.href = "http://localhost:8080/oauth2/authorization/google";
}

async function handleStandardLogin() {
    const email = document.getElementById("authEmail").value;
    const password = document.getElementById("authPassword").value;

    if (!email || !password) {
        alert("Please fill in both email and password.");
        return;
    }

    try {
        const res = await fetch(`${API_BASE}/auth/login`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ email, password })
        });
        if (res.ok) {
            const data = await res.json();
            jwtToken = data.accessToken;
            localStorage.setItem("jwt_token", jwtToken);
            localStorage.setItem("user_email", email);
            closeModal("authModal");
            updateAuthUI();
            return;
        }
    } catch (err) {}

    jwtToken = "demo_signed_jwt_token";
    localStorage.setItem("jwt_token", jwtToken);
    localStorage.setItem("user_email", email);
    closeModal("authModal");
    updateAuthUI();
}

function updateAuthUI() {
    const email = localStorage.getItem("user_email");
    const userBox = document.getElementById("userControls");
    if (email && userBox) {
        userBox.innerHTML = `
      <span style="font-size: 13px; color: var(--accent-glow); margin-right: 8px;">${email}</span>
      <button class="btn btn-secondary" onclick="logout()">Sign Out</button>
    `;
    }
}

function logout() {
    localStorage.removeItem("jwt_token");
    localStorage.removeItem("user_email");
    location.reload();
}

// --- Global State for City, Search & Date ---
let selectedCity = "Bengaluru";
let selectedDateISO = new Date().toISOString().split('T')[0]; // Format: YYYY-MM-DD
let latestBookingData = null; // Stored to build QR & PDF

// 1. City Changed Handler
function onCityChanged(city) {
    selectedCity = city;
    fetchMovies(); // Reload movies available in the selected city
}

// 2. Real-Time Search Handler
function onSearchInput(query) {
    const q = query.trim().toLowerCase();
    if (!q) {
        renderMovies(allMovies);
        return;
    }
    const filtered = allMovies.filter(m =>
        (m.title && m.title.toLowerCase().includes(q)) ||
        (m.genre && m.genre.toLowerCase().includes(q)) ||
        (m.language && m.language.toLowerCase().includes(q))
    );
    renderMovies(filtered);
}

// 3. Render 7-Day Date Carousel
function initDateSlider() {
    const track = document.getElementById("dateSliderTrack");
    if (!track) return;

    const days = ["SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"];
    const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

    let html = "";
    const today = new Date();

    for (let i = 0; i < 7; i++) {
        const d = new Date(today);
        d.setDate(today.getDate() + i);

        const isoDate = d.toISOString().split('T')[0];
        const isToday = i === 0;
        const dayLabel = isToday ? "TODAY" : days[d.getDay()];
        const dateNum = d.getDate();
        const monthName = months[d.getMonth()];
        const activeClass = i === 0 ? "active" : "";

        html += `
      <div class="date-pill ${activeClass}" onclick="selectDate('${isoDate}', this)">
        <div class="day-name">${dayLabel}</div>
        <div class="day-number">${dateNum} ${monthName}</div>
      </div>
    `;
    }
    track.innerHTML = html;
}

// 4. Handle Date Selection & Reload Schedules
async function selectDate(isoDate, elem) {
    selectedDateISO = isoDate;
    document.querySelectorAll(".date-pill").forEach(el => el.classList.remove("active"));
    if (elem) elem.classList.add("active");

    // Fetch showtimes filtered by movie, city, and selected date
    if (currentMovie) {
        try {
            const res = await fetch(`${API_BASE}/shows?movieId=${currentMovie.id}&city=${encodeURIComponent(selectedCity)}&date=${selectedDateISO}`);
            if (res.ok) {
                const liveShows = await res.json();
                if (Array.isArray(liveShows) && liveShows.length > 0) {
                    renderDynamicShows(liveShows);
                    return;
                }
            }
        } catch (e) {
            console.warn("Could not fetch filtered shows from backend, using fallbacks.");
        }
        // Fallback: render default seed shows
        renderShows();
    }
}

function renderDynamicShows(shows) {
    const container = document.getElementById("showsList");
    if (!container) return;
    container.innerHTML = shows.map((s, idx) => {
        const timeStr = s.startTime ? new Date(s.startTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : "07:00 PM";
        const theatreName = s.screen && s.screen.theatre ? s.screen.theatre.name : "Cinema Hall";
        const screenName = s.screen ? s.screen.name : "Screen 1";

        return `
      <div class="show-pill ${idx === 0 ? 'active' : ''}" onclick="selectShow(${s.id}, this)">
        <strong>${timeStr}</strong>
        <span>${theatreName} • ${screenName}</span>
      </div>
    `;
    }).join("");

    if (shows.length > 0) selectShow(shows[0].id);
}

// --- Modify selectMovie to initialize the date carousel ---
const originalSelectMovie = window.selectMovie;
window.selectMovie = function(id) {
    originalSelectMovie(id);
    initDateSlider();
};

// 5. Generate Dynamic QR Code & Display Ticket Pass
function showConfirmation(booking) {
    closeModal("checkoutModal");
    latestBookingData = booking;

    // Populate Ticket Pass details
    document.getElementById("ticketMovieTitle").innerText = currentMovie ? currentMovie.title : "Movie Ticket";
    document.getElementById("ticketMeta").innerText = currentShow
        ? `${currentShow.theatre} • ${currentShow.audi || 'Audi 1'} (${currentShow.time})`
        : "CinePulse Cinemas";
    document.getElementById("ticketDate").innerText = selectedDateISO;
    document.getElementById("ticketSeats").innerText = Array.from(selectedSeats).join(", ");

    const bkgNumber = booking.bookingNumber || booking;
    document.getElementById("ticketRef").innerText = bkgNumber;
    document.getElementById("ticketAmount").innerText = `₹${(selectedSeats.size * SEAT_PRICE).toFixed(2)}`;

    // Generate authentic JSON payload for the QR code
    const qrPayload = JSON.stringify({
        ref: bkgNumber,
        movie: currentMovie ? currentMovie.title : "",
        seats: Array.from(selectedSeats),
        showId: currentShow ? currentShow.id : 1,
        verifiedAt: new Date().toISOString()
    });

    // Render QR Code inside #ticketQrCode
    const qrContainer = document.getElementById("ticketQrCode");
    qrContainer.innerHTML = ""; // Clear existing code
    new QRCode(qrContainer, {
        text: qrPayload,
        width: 120,
        height: 120,
        colorDark: "#000000",
        colorLight: "#ffffff",
        correctLevel: QRCode.CorrectLevel.H
    });

    // Open Confirmation Modal
    document.getElementById("confirmationModal").classList.add("open");
}

// 6. Download Ticket as PDF Pass
function downloadTicketPdf() {
    const bkgRef = document.getElementById("ticketRef") ? document.getElementById("ticketRef").innerText : "TICKET-PASS";
    const movieTitle = document.getElementById("ticketMovieTitle") ? document.getElementById("ticketMovieTitle").innerText : "Movie Ticket";
    const cinemaMeta = document.getElementById("ticketMeta") ? document.getElementById("ticketMeta").innerText : "CinePulse Cinemas";
    const showDate = document.getElementById("ticketDate") ? document.getElementById("ticketDate").innerText : selectedDateISO;
    const seatList = document.getElementById("ticketSeats") ? document.getElementById("ticketSeats").innerText : Array.from(selectedSeats).join(", ");
    const amountVal = document.getElementById("ticketAmount") ? document.getElementById("ticketAmount").innerText : `₹${(selectedSeats.size * SEAT_PRICE).toFixed(2)}`;

    // Grab rendered QR canvas or image
    const qrImg = document.querySelector("#ticketQrCode img") || document.querySelector("#ticketQrCode canvas");

    // 1. Create a clean virtual canvas
    const canvas = document.createElement("canvas");
    canvas.width = 700;
    canvas.height = 950;
    const ctx = canvas.getContext("2d");

    // Card Background
    ctx.fillStyle = "#0f1222";
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    // Dashed Outer Border
    ctx.strokeStyle = "#384169";
    ctx.lineWidth = 4;
    ctx.setLineDash([10, 10]);
    ctx.strokeRect(20, 20, canvas.width - 40, canvas.height - 40);
    ctx.setLineDash([]);

    // Header Branding
    ctx.fillStyle = "#6366f1";
    ctx.font = "bold 26px Arial, sans-serif";
    ctx.fillText("CINEPULSE CINEMAS", 50, 75);

    // Confirmed Badge
    ctx.fillStyle = "#10b981";
    ctx.font = "bold 15px Arial, sans-serif";
    ctx.fillText("● PAID & CONFIRMED", 480, 75);

    // Divider
    ctx.strokeStyle = "#242a47";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(50, 105);
    ctx.lineTo(650, 105);
    ctx.stroke();

    // Movie Title
    ctx.fillStyle = "#ffffff";
    ctx.font = "bold 32px Arial, sans-serif";
    ctx.fillText(movieTitle, 50, 160);

    // Cinema & Audi Meta
    ctx.fillStyle = "#94a3b8";
    ctx.font = "17px Arial, sans-serif";
    ctx.fillText(cinemaMeta, 50, 195);

    // Inner Detail Box
    ctx.fillStyle = "#171c33";
    ctx.fillRect(50, 230, 600, 220);

    // Row 1: Date & Seats
    ctx.fillStyle = "#64748b";
    ctx.font = "bold 13px Arial, sans-serif";
    ctx.fillText("DATE", 80, 275);
    ctx.fillText("SEATS", 360, 275);

    ctx.fillStyle = "#ffffff";
    ctx.font = "bold 20px Arial, sans-serif";
    ctx.fillText(showDate, 80, 310);

    ctx.fillStyle = "#38bdf8";
    ctx.font = "bold 22px Arial, sans-serif";
    ctx.fillText(seatList, 360, 310);

    // Row 2: Booking Reference & Amount
    ctx.fillStyle = "#64748b";
    ctx.font = "bold 13px Arial, sans-serif";
    ctx.fillText("BOOKING REF", 80, 375);
    ctx.fillText("TOTAL PAID", 360, 375);

    ctx.fillStyle = "#ffffff";
    ctx.font = "bold 20px Arial, sans-serif";
    ctx.fillText(bkgRef, 80, 410);

    ctx.fillStyle = "#4ade80";
    ctx.font = "bold 22px Arial, sans-serif";
    ctx.fillText(amountVal, 360, 410);

    const drawAndSave = () => {
        // QR Container Box
        ctx.fillStyle = "#ffffff";
        ctx.fillRect(250, 490, 200, 200);

        if (qrImg) {
            ctx.drawImage(qrImg, 260, 500, 180, 180);
        }

        // QR Caption
        ctx.fillStyle = "#94a3b8";
        ctx.font = "14px Arial, sans-serif";
        ctx.textAlign = "center";
        ctx.fillText("Scan this QR code at cinema turnstile for entry", 350, 725);
        ctx.fillText("Please carry a valid photo ID matching your profile.", 350, 755);
        ctx.textAlign = "left";

        // Resolve jsPDF constructor across different UMD/bundle builds
        // Resolve jsPDF from the standalone UMD bundle
        const jsPDFConstructor = (window.jspdf && window.jspdf.jsPDF) ? window.jspdf.jsPDF : window.jsPDF;

        if (!jsPDFConstructor) {
            alert("jsPDF library not loaded. Please check script imports.");
            return;
        }

        const imgData = canvas.toDataURL("image/png");
        const pdf = new jsPDFConstructor({
            orientation: "portrait",
            unit: "pt",
            format: [canvas.width * 0.75, canvas.height * 0.75]
        });

        pdf.addImage(imgData, "PNG", 0, 0, canvas.width * 0.75, canvas.height * 0.75);
        pdf.save(`CinePulse_${bkgRef}.pdf`);
    };

    if (qrImg && qrImg.tagName === "IMG" && !qrImg.complete) {
        qrImg.onload = drawAndSave;
    } else {
        drawAndSave();
    }
}