// Cardinal's application interface, for a program of another app on the
// phone (applications.md). An app that uses it copies this file, as it is,
// into its own src/main/aidl/network/cardinal/apps/.
package network.cardinal.apps;

import android.os.ParcelFileDescriptor;

interface IApplicationInterface {
    // A new connection to the application interface, for the app calling,
    // named by its package and signing certificate: a SOCK_SEQPACKET
    // socket, one record of the base encoding to a message. It waits on
    // Cardinal, so it is not called on the main thread. Cardinal says no
    // with a SecurityException (it cannot name the app) or an
    // IllegalStateException (it is not running, or would not take it).
    ParcelFileDescriptor connect();
}
