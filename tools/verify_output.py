#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
tools/verify_output.py
Doğrulama betiği:
1. turkey_provinces.json dosyasının doğru şemada olduğunu doğrular:
   {"viewBox": {"w": 1024, "h": 500}, "provinces": [...]}
2. 81 benzersiz plaka çıktığını doğrular (1..81).
3. Hiçbir ilin boş veya eksik olmadığını doğrular (81 il).
4. turkey.svg içindeki 99 path'in her birinin tam olarak BİR KEZ kullanıldığını doğrular.
5. Başarısızlık durumunda exit(1), başarı durumunda exit(0) ile döner.
"""

import os
import sys
import json
import xml.etree.ElementTree as ET

# Windows konsol kodlama koruması
if hasattr(sys.stdout, 'buffer'):
    import io
    sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')

def verify():
    root_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    svg_file = os.path.join(root_dir, 'turkey.svg')
    json_file = os.path.join(root_dir, 'app', 'src', 'main', 'assets', 'map', 'turkey_provinces.json')
    preview_file = os.path.join(root_dir, 'tools', 'preview.html')
    issues_file = os.path.join(root_dir, 'tools', 'ESLEME_SORUNLARI.md')

    print("=== TÜRKIYE SVG HARİTA ÇIKTILARI DOĞRULAMA TESTİ ===")

    # 1. Dosya varlık kontrolleri
    assert os.path.exists(svg_file), "HATA: Orijinal turkey.svg bulunamadı!"
    assert os.path.exists(json_file), "HATA: turkey_provinces.json bulunamadı!"
    assert os.path.exists(preview_file), "HATA: preview.html bulunamadı!"
    assert os.path.exists(issues_file), "HATA: ESLEME_SORUNLARI.md bulunamadı!"
    print("1. Gerekli tüm dosyalar mevcut.")

    # 2. Orijinal SVG path'lerini oku
    tree = ET.parse(svg_file)
    root = tree.getroot()
    svg_paths = [e.get('d', '').strip() for e in root.iter() if e.tag.endswith('path')]
    total_svg_paths = len(svg_paths)
    print(f"2. Orijinal SVG Path Sayısı: {total_svg_paths} (Beklenen: 99)")
    assert total_svg_paths == 99, f"SVG'de 99 path olmalıydı, {total_svg_paths} bulundu."

    # 3. JSON verisini oku ve kök şemayı doğrula
    with open(json_file, 'r', encoding='utf-8') as f:
        data = json.load(f)

    assert isinstance(data, dict), "HATA: JSON kökü bir nesne (dict) olmalıdır!"
    assert "viewBox" in data, "HATA: JSON kökünde 'viewBox' bulunmalıdır!"
    assert data["viewBox"] == {"w": 1024, "h": 500}, f"HATA: viewBox {{\"w\": 1024, \"h\": 500}} olmalıdır, bulunan: {data['viewBox']}"
    assert "provinces" in data, "HATA: JSON kökünde 'provinces' dizisi bulunmalıdır!"
    
    provinces = data["provinces"]
    assert isinstance(provinces, list), "HATA: 'provinces' bir dizi olmalıdır!"
    print(f"3. JSON Kök Şeması ve ViewBox (w: 1024, h: 500) doğrulandı.")

    # 4. 81 benzersiz plaka ve eksiksiz il kontrolü
    plates = [p.get('plate') for p in provinces]
    unique_plates = set(plates)
    print(f"4. Benzersiz Plaka Sayısı: {len(unique_plates)} / 81")
    assert len(provinces) == 81, f"JSON listesinde 81 il olmalı, {len(provinces)} bulundu."
    assert len(unique_plates) == 81, f"81 benzersiz plaka olmalı, {len(unique_plates)} bulundu."
    assert unique_plates == set(range(1, 82)), "Tüm plakalar (1-81) eksiksiz bulunmalıdır!"

    # 5. Her il için alan doğrulamaları
    used_paths = []
    for p in provinces:
        plate = p.get('plate')
        name = p.get('name')
        city_id = p.get('cityId')
        
        assert city_id and isinstance(city_id, str), f"İl {plate} ({name}) için geçerli 'cityId' bulunamadı!"
        assert name and isinstance(name, str), f"İl {plate} için 'name' bulunamadı!"
        assert 'paths' in p and isinstance(p['paths'], list) and len(p['paths']) > 0, f"İl {plate} ({name}) için en az bir path bulunmalıdır!"
        assert 'centroid' in p and isinstance(p['centroid'], list) and len(p['centroid']) == 2, f"İl {plate} için centroid [x, y] olmalıdır!"
        assert 'bbox' in p and isinstance(p['bbox'], list) and len(p['bbox']) == 4, f"İl {plate} için bbox [x1, y1, x2, y2] olmalıdır!"
        
        for d in p['paths']:
            used_paths.append(d.strip())

    total_used_paths = len(used_paths)
    unique_used_paths = set(used_paths)
    print(f"5. JSON'da Kullanılan Path Sayısı: {total_used_paths} / 99")
    print(f"6. Benzersiz Kullanılan Path Sayısı: {len(unique_used_paths)} / 99")

    assert total_used_paths == 99, f"Toplam 99 path kullanılmalı, {total_used_paths} kullanıldı."
    assert len(unique_used_paths) == 99, "Her path tam olarak bir kez kullanılmalı! Tekrar eden path var."

    # 6. Orijinal SVG ile birebir küme eşitliği kontrolü
    svg_set = set(svg_paths)
    diff = svg_set ^ unique_used_paths
    print(f"7. Orijinal SVG Path Seti ile Eşleşme Farkı: {len(diff)}")
    assert len(diff) == 0, f"Kullanılan path'ler orijinal SVG'deki path'lerle birebir eşleşmiyor! Fark: {len(diff)}"

    print("\n[BASARILI] TUM ASSERTION'LAR VE DOGRULAMALAR EKSIKSIZ GECTI!")
    return True

if __name__ == '__main__':
    try:
        verify()
        sys.exit(0)
    except AssertionError as e:
        print(f"\n[DOGRULAMA HATASI] {e}")
        sys.exit(1)
    except Exception as ex:
        print(f"\n[BEKLENMEDIK HATA] {ex}")
        sys.exit(1)
