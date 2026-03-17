<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Random Image</title>
    <style>
        *, *::before, *::after { box-sizing: border-box; margin: 0; padding: 0; }

        body {
            font-family: 'Segoe UI', Arial, sans-serif;
            background: #f0f0f0;
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            align-items: center;
            padding: 2.5rem 1rem;
        }

        h1 {
            font-size: 2rem;
            color: #1a1a1a;
            margin-bottom: 0.4rem;
            letter-spacing: -0.5px;
        }

        .subtitle {
            color: #777;
            font-size: 0.9rem;
            margin-bottom: 2rem;
        }

        #loadBtn {
            background: #e84a2f;
            color: #fff;
            border: none;
            padding: 0.8rem 2.2rem;
            font-size: 1rem;
            font-weight: 600;
            border-radius: 8px;
            cursor: pointer;
            transition: background 0.15s, transform 0.1s;
            box-shadow: 0 2px 6px rgba(232,74,47,0.35);
        }
        #loadBtn:hover:not(:disabled) { background: #c73a22; transform: translateY(-1px); }
        #loadBtn:active:not(:disabled) { transform: translateY(0); }
        #loadBtn:disabled { background: #bbb; box-shadow: none; cursor: not-allowed; }

        #gallery {
            display: flex;
            flex-direction: column;
            align-items: center;
            gap: 2rem;
            margin-top: 2.5rem;
            width: 100%;
        }

        .comic-card {
            background: #fff;
            border-radius: 10px;
            box-shadow: 0 3px 12px rgba(0,0,0,0.1);
            overflow: hidden;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            min-height: 110px;
            transition: box-shadow 0.2s;
        }
        .comic-card:hover { box-shadow: 0 6px 20px rgba(0,0,0,0.15); }

        .comic-card img {
            display: block;
        }

        .caption {
            padding: 0.5rem 1rem 0.75rem;
            font-size: 0.82rem;
            color: #666;
            text-align: center;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            width: 100%;
        }

        .placeholder {
            color: #aaa;
            font-size: 0.85rem;
            padding: 2rem 2.5rem;
            display: flex;
            flex-direction: column;
            align-items: center;
            gap: 0.6rem;
        }

        .spinner {
            width: 28px;
            height: 28px;
            border: 3px solid #eee;
            border-top-color: #e84a2f;
            border-radius: 50%;
            animation: spin 0.7s linear infinite;
        }

        @keyframes spin { to { transform: rotate(360deg); } }

        .error-text { color: #e84a2f; font-size: 0.82rem; padding: 1.5rem; }
    </style>
</head>
<body>
    <h1>&#127922; Random Image</h1>
    <p class="subtitle">Serving from local archive</p>
    <button id="loadBtn">Load 5 Random Images</button>
    <div id="gallery"></div>

    <script>
        const COUNT   = 5;
        const btn     = document.getElementById('loadBtn');
        const gallery = document.getElementById('gallery');

        function revokeGalleryBlobs() {
            gallery.querySelectorAll('img').forEach(img => {
                if (img.src.startsWith('blob:')) URL.revokeObjectURL(img.src);
            });
        }

        btn.addEventListener('click', () => {
            btn.disabled    = true;
            btn.textContent = 'Loading\u2026';
            revokeGalleryBlobs();
            gallery.innerHTML = '';

            const cards = Array.from({ length: COUNT }, () => {
                const card = document.createElement('div');
                card.className = 'comic-card';
                card.innerHTML = '<div class="placeholder"><div class="spinner"></div><span>Loading\u2026</span></div>';
                gallery.appendChild(card);
                return card;
            });

            const loads = cards.map((card) =>
                fetch('/random-image')
                    .then(resp => {
                        if (!resp.ok) throw new Error();
                        const filename = decodeURIComponent(resp.headers.get('X-Filename') || '')
                                .replace(/\.[^.]+$/, '');
                        return resp.blob().then(blob => ({ blob, filename }));
                    })
                    .then(({ blob, filename }) => {
                        const img = new Image();
                        const blobUrl = URL.createObjectURL(blob);
                        img.onload = () => URL.revokeObjectURL(blobUrl);
                        img.src = blobUrl;
                        card.innerHTML = '';
                        const cap = document.createElement('div');
                        cap.className = 'caption';
                        cap.textContent = filename;
                        card.appendChild(cap);
                        card.appendChild(img);
                    })
                    .catch(() => {
                        card.innerHTML = '<span class="error-text">Failed to load</span>';
                    })
            );

            Promise.all(loads).then(() => {
                btn.disabled    = false;
                btn.textContent = 'Load ' + COUNT + ' Random Images';
            });
        });
    </script>
</body>
</html>
