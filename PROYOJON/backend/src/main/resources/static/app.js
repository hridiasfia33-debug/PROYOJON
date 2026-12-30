
const descriptions = {
    KrishiBondhu: [
        "AGRICULTURE",
        "KrishiBondhu",
        "Support farmers through worker connections, equipment sharing and agriculture-related requests.",
        "🌾"
    ],
    BloodConnect: [
        "LIFE SAVING",
        "BloodConnect",
        "Create blood requests and help connect people with potential donors.",
        "❤"
    ],
    ResourceShare: [
        "SHARED RESOURCES",
        "ResourceShare",
        "Borrow, lend and coordinate the sharing of useful community resources.",
        "♧"
    ],
    SkillShare: [
        "LEARNING & GROWTH",
        "SkillShare",
        "Share your knowledge, find a mentor and request learning support.",
        "✦"
    ]
};

let current = "home";
let currentUser = null;

// SAFE TEXT
function esc(s) {
    return String(s ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[c]));
}

// API HELPER
async function api(url, options = {}) {
    const response = await fetch(url, {
        ...options,
        headers: {
            "Content-Type": "application/json",
            ...(options.headers || {})
        }
    });

    const data = await response.json();

    if (!response.ok) {
        throw new Error(data.message || "Request failed");
    }

    return data;
}

// UPDATE PROFILE
function updateProfile(name) {
    const profile = document.querySelector(".profile");

    if (!profile) return;

    const avatar = profile.querySelector(".avatar");

    if (avatar) {
        avatar.textContent = name.charAt(0).toUpperCase();
    }

    let details = profile.querySelector(".profile-details");

    if (!details) {
        details = document.createElement("div");
        details.className = "profile-details";
        profile.appendChild(details);
    }

    details.innerHTML = `
        <b>${esc(name)}</b>
        <small>Community Member</small>
    `;

    let logoutButton = document.getElementById("logoutButton");

    if (!logoutButton) {
        logoutButton = document.createElement("button");
        logoutButton.id = "logoutButton";
        logoutButton.className = "outline";
        logoutButton.textContent = "Logout";
        logoutButton.style.marginTop = "12px";
        logoutButton.style.width = "100%";
        logoutButton.onclick = logout;
        profile.appendChild(logoutButton);
    }
}

// NAVIGATION
function go(page) {
    if (page !== "home" && !descriptions[page]) return;

    current = page;

    document.querySelectorAll(".nav").forEach(b => {
        b.classList.toggle("active", b.dataset.page === page);
    });

    document.getElementById("homePage")
        .classList.toggle("hidden", page !== "home");

    document.getElementById("modulePage")
        .classList.toggle("hidden", page === "home");

    if (page !== "home") {
        const d = descriptions[page];

        document.getElementById("moduleTag").textContent = d[0];
        document.getElementById("moduleTitle").textContent = d[1];
        document.getElementById("moduleDesc").textContent = d[2];
        document.getElementById("moduleIcon").textContent = d[3];

        document.getElementById("fModule").value = page;

        loadRequests(page);

    } else {
        document.getElementById("heading").textContent =
            "Good things happen when we help.";

        document.getElementById("subheading").textContent =
            "Find support, share resources and grow together.";
    }
}

// NAV BUTTONS
document.querySelectorAll(".nav").forEach(b => {
    b.addEventListener("click", () => go(b.dataset.page));
});

// LOAD COMMUNITY REQUESTS
async function loadRequests(module) {
    const box = document.getElementById("requests");

    box.innerHTML =
        '<p class="muted">Loading community requests...</p>';

    try {
        const rows = await api(
            "/api/requests?module=" + encodeURIComponent(module)
        );

        box.innerHTML = rows.length
            ? rows.map(x => `
                <article class="request">
                    <div>
                        <small>${esc(x.status)} · ${esc(x.created_at || "")}</small>
                        <h3>${esc(x.title)}</h3>
                        <p>
                            ${esc(x.details)}
                            · Contact: ${esc(x.contact)}
                        </p>
                    </div>

                    ${x.canManage ? `
                        <div class="actions">
                            <button onclick="status(${x.id}, 'Closed')">
                                Close
                            </button>

                            <button onclick="removeReq(${x.id})">
                                Delete
                            </button>
                        </div>
                    ` : ""}
                </article>
            `).join("")
            : '<p class="muted">No requests yet. Create the first one.</p>';

    } catch (error) {
        box.innerHTML =
            '<p class="muted">Could not load requests. Please try again.</p>';
    }
}

// OPEN REQUEST FORM
function openForm() {
    if (!currentUser) {
        document.getElementById("authPage").classList.remove("hidden");
        showLogin();
        return;
    }

    document.getElementById("modal").classList.remove("hidden");

    document.getElementById("fModule").value =
        current === "home" ? "KrishiBondhu" : current;
}

// CLOSE REQUEST FORM
function closeForm() {
    document.getElementById("modal").classList.add("hidden");
}

// CREATE REQUEST
document.getElementById("requestForm")
    .addEventListener("submit", async function(e) {

        e.preventDefault();

        const body = {
            module: document.getElementById("fModule").value,
            title: document.getElementById("fTitle").value,
            details: document.getElementById("fDetails").value,
            contact: document.getElementById("fContact").value
        };

        const message = document.getElementById("formMsg");

        try {
            const result = await api("/api/requests", {
                method: "POST",
                body: JSON.stringify(body)
            });

            if (result.success) {
                e.target.reset();
                closeForm();

                if (current !== "home") {
                    loadRequests(current);
                } else {
                    alert("Request published successfully!");
                }
            } else {
                message.textContent =
                    result.message || "Could not publish request.";
            }

        } catch (error) {
            message.textContent = error.message;
        }
    });

// UPDATE REQUEST STATUS
async function status(id, s) {
    try {
        const result = await api("/api/requests/" + id + "/status", {
            method: "PUT",
            body: JSON.stringify({ status: s })
        });

        if (result.success) {
            loadRequests(current);
        } else {
            alert("You cannot update this request.");
        }

    } catch (error) {
        alert(error.message);
    }
}

// DELETE REQUEST
async function removeReq(id) {
    if (!confirm("Delete this request?")) return;

    try {
        const result = await api("/api/requests/" + id, {
            method: "DELETE"
        });

        if (result.success) {
            loadRequests(current);
        } else {
            alert("You cannot delete this request.");
        }

    } catch (error) {
        alert(error.message);
    }
}

// SHOW LOGIN FORM
function showLogin() {
    document.getElementById("loginForm")
        .classList.remove("hidden");

    document.getElementById("registerForm")
        .classList.add("hidden");

    document.getElementById("authMessage").textContent = "";
}

// SHOW REGISTER FORM
function showRegister() {
    document.getElementById("registerForm")
        .classList.remove("hidden");

    document.getElementById("loginForm")
        .classList.add("hidden");

    document.getElementById("authMessage").textContent = "";
}

// REGISTER
document.getElementById("registerForm")
    .addEventListener("submit", async function(e) {

        e.preventDefault();

        const message = document.getElementById("authMessage");

        const body = {
            name: document.getElementById("regName").value.trim(),
            email: document.getElementById("regEmail").value.trim(),
            password: document.getElementById("regPassword").value
        };

        try {
            const result = await api("/api/register", {
                method: "POST",
                body: JSON.stringify(body)
            });

            message.textContent = result.message;

            if (result.success) {
                e.target.reset();
                showLogin();

                message.textContent =
                    "Account created! Please login.";
            }

        } catch (error) {
            message.textContent = error.message;
        }
    });

// LOGIN
document.getElementById("loginForm")
    .addEventListener("submit", async function(e) {

        e.preventDefault();

        const message = document.getElementById("authMessage");

        const body = {
            email: document.getElementById("loginEmail").value.trim(),
            password: document.getElementById("loginPassword").value
        };

        try {
            const result = await api("/api/login", {
                method: "POST",
                body: JSON.stringify(body)
            });

            if (result.success) {
                currentUser = result;

                document.getElementById("authPage")
                    .classList.add("hidden");

                e.target.reset();

                updateProfile(result.name);

                if (current !== "home") {
                    loadRequests(current);
                }

                alert("Welcome to PROYOJON, " + result.name + "!");

            } else {
                message.textContent =
                    result.message || "Invalid email or password.";
            }

        } catch (error) {
            message.textContent = error.message;
        }
    });

// CHECK LOGIN SESSION
async function checkSession() {
    try {
        const result = await api("/api/me");

        if (result.loggedIn) {
            currentUser = result;

            document.getElementById("authPage")
                .classList.add("hidden");

            updateProfile(result.name);
        } else {
            currentUser = null;
            document.getElementById("authPage")
                .classList.remove("hidden");
        }

    } catch (error) {
        console.log("Session check failed:", error);
    }
}

// LOGOUT
async function logout() {
    try {
        await api("/api/logout", {
            method: "POST"
        });

        currentUser = null;

        document.getElementById("authPage")
            .classList.remove("hidden");

        document.getElementById("loginForm").reset();

        const button = document.getElementById("logoutButton");

        if (button) button.remove();

        showLogin();

        alert("You have logged out successfully.");

    } catch (error) {
        alert("Logout failed. Please try again.");
    }
}

// START APPLICATION
checkSession();