// Firebase configuration
const firebaseConfig = {
    apiKey: "AIzaSyD7B0AlzXmBVbndumdKeFElML3e6Ncz9q4",
    authDomain: "attendance-ed315.firebaseapp.com",
    projectId: "attendance-ed315",
    storageBucket: "attendance-ed315.firebasestorage.app",
    messagingSenderId: "987135484433",
    appId: "1:987135484433:web:6100ca3bdefefc9ab007b0"
};

// Initialize Firebase
firebase.initializeApp(firebaseConfig);
const auth = firebase.auth();
const db = firebase.firestore();

// DOM Elements
const states = {
    loading: document.getElementById('loading'),
    signin: document.getElementById('signin'),
    success: document.getElementById('success'),
    late: document.getElementById('late'),
    already: document.getElementById('already'),
    expired: document.getElementById('expired'),
    error: document.getElementById('error'),
    invalid: document.getElementById('invalid')
};

const classNameEl = document.getElementById('className');
const signinBtn = document.getElementById('signinBtn');
const studentInfoEl = document.getElementById('studentInfo');
const lateStudentInfoEl = document.getElementById('lateStudentInfo');
const errorMessageEl = document.getElementById('errorMessage');
const retryBtn = document.getElementById('retryBtn');

// Get session ID from URL
const urlParams = new URLSearchParams(window.location.search);
const sessionId = urlParams.get('s');

let currentSession = null;

// Show a specific state
function showState(stateName) {
    Object.keys(states).forEach(key => {
        states[key].classList.add('hidden');
    });
    if (states[stateName]) {
        states[stateName].classList.remove('hidden');
    }
}

// Initialize
async function init() {
    if (!sessionId) {
        showState('invalid');
        return;
    }

    try {
        // Fetch session data
        const sessionDoc = await db.collection('sessions').doc(sessionId).get();
        
        if (!sessionDoc.exists) {
            showState('invalid');
            return;
        }

        currentSession = { id: sessionDoc.id, ...sessionDoc.data() };
        classNameEl.textContent = currentSession.className;

        // Check if session is expired
        const now = new Date();
        const expiresAt = currentSession.expiresAt.toDate();
        const graceExpiresAt = currentSession.graceExpiresAt.toDate();

        if (now > graceExpiresAt) {
            showState('expired');
            return;
        }

        // Check auth state
        auth.onAuthStateChanged(async (user) => {
            if (user) {
                await markAttendance(user);
            } else {
                showState('signin');
            }
        });

    } catch (error) {
        console.error('Init error:', error);
        showState('error');
        errorMessageEl.textContent = error.message;
    }
}

// Sign in with Google
signinBtn.addEventListener('click', async () => {
    signinBtn.disabled = true;
    try {
        const provider = new firebase.auth.GoogleAuthProvider();
        await auth.signInWithPopup(provider);
    } catch (error) {
        console.error('Sign in error:', error);
        signinBtn.disabled = false;
        
        if (error.code !== 'auth/popup-closed-by-user') {
            showState('error');
            errorMessageEl.textContent = error.message;
        }
    }
});

// Mark attendance
async function markAttendance(user) {
    showState('loading');

    try {
        // Check if already marked
        const existingQuery = await db.collection('attendance')
            .doc(sessionId)
            .collection('records')
            .where('studentEmail', '==', user.email)
            .get();

        if (!existingQuery.empty) {
            showState('already');
            return;
        }

        // Check timing
        const now = new Date();
        const expiresAt = currentSession.expiresAt.toDate();
        const graceExpiresAt = currentSession.graceExpiresAt.toDate();

        if (now > graceExpiresAt) {
            showState('expired');
            return;
        }

        const isLate = now > expiresAt;
        const status = isLate ? 'LATE' : 'PRESENT';

        // Record attendance
        await db.collection('attendance')
            .doc(sessionId)
            .collection('records')
            .add({
                sessionId: sessionId,
                classId: currentSession.classId,
                studentEmail: user.email,
                studentName: user.displayName || user.email,
                markedAt: firebase.firestore.FieldValue.serverTimestamp(),
                status: status
            });

        // Show success
        if (isLate) {
            showState('late');
            lateStudentInfoEl.textContent = `Signed in as ${user.displayName || user.email}`;
        } else {
            showState('success');
            studentInfoEl.textContent = `Signed in as ${user.displayName || user.email}`;
        }

    } catch (error) {
        console.error('Mark attendance error:', error);
        showState('error');
        errorMessageEl.textContent = error.message;
    }
}

// Retry button
retryBtn.addEventListener('click', () => {
    location.reload();
});

// Start
init();
