package it.tvitalia.siti;

import android.os.Build;
import android.webkit.WebView;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import org.chromium.support_lib_boundary.WebViewProviderBoundaryInterface;
import org.chromium.support_lib_boundary.WebViewProviderFactoryBoundaryInterface;

/** Mette uno script all'inizio di ogni pagina e di ogni riquadro (iframe), anche di altri siti: lo fa la WebView stessa, con la stessa porta che usa la libreria androidx.webkit. */
final class Dentro {
    private Dentro() { }
    /** false se la WebView di questo box e' troppo vecchia: allora si entra solo nella pagina principale. */
    static boolean metti(WebView w, String script) {
        try {
            ClassLoader l = caricatore();
            Method m = Class.forName("org.chromium.support_lib_glue.SupportLibReflectionUtil", false, l).getDeclaredMethod("createWebViewProviderFactory"); m.setAccessible(true);
            WebViewProviderFactoryBoundaryInterface f = come(WebViewProviderFactoryBoundaryInterface.class, (InvocationHandler) m.invoke(null)); boolean si = false;
            for (String x : f.getSupportedFeatures()) if (x.startsWith("DOCUMENT_START_SCRIPT")) si = true; if (!si) return false;
            come(WebViewProviderBoundaryInterface.class, f.createWebView(w)).addDocumentStartJavaScript(script, new String[] {"*"}); return true;
        } catch (Throwable e) { return false; }
    }
    private static ClassLoader caricatore() throws Exception { if (Build.VERSION.SDK_INT >= 28) return (ClassLoader) WebView.class.getMethod("getWebViewClassLoader").invoke(null); Method m = WebView.class.getDeclaredMethod("getFactory"); m.setAccessible(true); return m.invoke(null).getClass().getClassLoader(); }
    private static <T> T come(Class<T> k, InvocationHandler h) { return k.cast(Proxy.newProxyInstance(Dentro.class.getClassLoader(), new Class<?>[] {k}, h)); }
}
