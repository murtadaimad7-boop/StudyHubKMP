import SwiftUI
import WebKit
import AVKit
import StudyHubShared

@main
struct StudyHubApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .ignoresSafeArea()
        }
    }
}

struct ContentView: View {
    @State private var videoURL: URL?

    var body: some View {
        OfflineWebView(onPlayVideo: { relPath in
            let clean = StudyCatalog.shared.normalizeAssetPath(rawPath: relPath)
            if let www = Bundle.main.url(forResource: "www", withExtension: nil) {
                let url = www.appendingPathComponent(clean)
                if FileManager.default.fileExists(atPath: url.path) {
                    videoURL = url
                }
            }
        })
        .fullScreenCover(item: Binding(
            get: { videoURL.map { IdentifiableURL(url: $0) } },
            set: { if $0 == nil { videoURL = nil } }
        )) { item in
            NativeVideoPlayer(url: item.url)
                .ignoresSafeArea()
        }
    }
}

struct IdentifiableURL: Identifiable {
    let id = UUID()
    let url: URL
}

struct NativeVideoPlayer: UIViewControllerRepresentable {
    let url: URL

    func makeUIViewController(context: Context) -> AVPlayerViewController {
        let vc = AVPlayerViewController()
        let player = AVPlayer(url: url)
        vc.player = player
        player.play()
        return vc
    }

    func updateUIViewController(_ uiViewController: AVPlayerViewController, context: Context) {}
}

struct OfflineWebView: UIViewRepresentable {
    let onPlayVideo: (String) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onPlayVideo: onPlayVideo) }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        config.userContentController.add(context.coordinator, name: "iosVideo")

        let webView = WKWebView(frame: .zero, configuration: config)
        webView.isOpaque = false
        webView.backgroundColor = UIColor(red: 11/255, green: 17/255, blue: 32/255, alpha: 1)
        webView.allowsBackForwardNavigationGestures = true

        if let www = Bundle.main.url(forResource: "www", withExtension: nil) {
            let entry = www.appendingPathComponent(StudyCatalog.shared.ENTRY_HTML)
            webView.loadFileURL(entry, allowingReadAccessTo: www)
        }
        return webView
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {}

    class Coordinator: NSObject, WKScriptMessageHandler {
        let onPlayVideo: (String) -> Void
        init(onPlayVideo: @escaping (String) -> Void) { self.onPlayVideo = onPlayVideo }

        func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
            if message.name == "iosVideo", let path = message.body as? String {
                DispatchQueue.main.async { self.onPlayVideo(path) }
            }
        }
    }
}
