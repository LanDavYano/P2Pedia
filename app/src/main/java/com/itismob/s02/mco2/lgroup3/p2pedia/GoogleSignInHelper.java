package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.app.Activity;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/**
 * "Continue with Google": shows the Google account picker (Credential Manager), then checks the
 * chosen account with Firebase Authentication. The P2Pedia account itself stays in UserDatabase:
 * UserManager.loginWithGoogle() finds or links it using the Google ID and email returned here.
 *
 * Needs app/google-services.json from a Firebase project with the Google sign-in method enabled
 * (it provides R.string.default_web_client_id) and this computer's SHA-1 added to that project.
 */
public final class GoogleSignInHelper {

    /** The verified Google account. uid is Firebase's ID for it and never changes. */
    public static final class GoogleAccount {
        public final String uid, email, displayName;

        GoogleAccount(String uid, String email, String displayName) {
            this.uid = uid;
            this.email = email;
            this.displayName = displayName;
        }
    }

    public interface Listener {
        void onSignedIn(GoogleAccount account);
        void onCancelled();                 // the user closed the account picker
        void onFailed(int messageResId);    // a string resource explaining what went wrong
    }

    private static final String TAG = "GoogleSignInHelper";

    private final Activity activity;
    private final CredentialManager credentialManager;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public GoogleSignInHelper(Activity activity) {
        this.activity = activity;
        this.credentialManager = CredentialManager.create(activity);
    }

    public void signIn(Listener listener) {
        // Step 1. Ask for a Google account (always shows the account picker)
        GetSignInWithGoogleOption googleOption =
                new GetSignInWithGoogleOption.Builder(activity.getString(R.string.default_web_client_id)).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build();

        credentialManager.getCredentialAsync(activity, request, new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleCredential(response.getCredential(), listener);
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            listener.onCancelled();
                        } else if (e instanceof NoCredentialException) {
                            listener.onFailed(R.string.error_google_no_account);
                        } else {
                            Log.w(TAG, "Google account picker failed", e);
                            listener.onFailed(R.string.error_google_failed);
                        }
                    }
                });
    }

    // Step 2. Turn the picked account into a Google ID token
    private void handleCredential(Credential credential, Listener listener) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            listener.onFailed(R.string.error_google_failed);
            return;
        }
        String idToken;
        try {
            idToken = GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
        } catch (Exception e) {
            Log.w(TAG, "Could not read the Google ID token", e);
            listener.onFailed(R.string.error_google_failed);
            return;
        }

        // Step 3. Let Firebase check the token, then read the verified account
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(activity, task -> {
                    FirebaseUser user = task.isSuccessful() && task.getResult() != null
                            ? task.getResult().getUser() : null;
                    if (user == null || user.getEmail() == null) {
                        Log.w(TAG, "Firebase sign-in with Google failed", task.getException());
                        listener.onFailed(R.string.error_google_failed);
                        return;
                    }
                    GoogleAccount account = new GoogleAccount(user.getUid(), user.getEmail(),
                            user.getDisplayName() != null ? user.getDisplayName() : "");
                    // P2Pedia keeps its own session (UserDatabase), so Firebase is not kept signed in
                    auth.signOut();
                    listener.onSignedIn(account);
                });
    }
}
