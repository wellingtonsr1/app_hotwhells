#!/usr/bin/env python3
"""Seed de dados ficticios para auditoria do Gerador de Anuncios (spec 038)."""
from __future__ import annotations
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "build" / "ads-seed"
IMAGES = ROOT / "images"
TS = 1_700_000_000_000

random.seed(42)

def make_image(path, w, h, label, color):
    img = Image.new("RGB", (w, h), color)
    d = ImageDraw.Draw(img)
    d.rectangle([10, 10, w-10, h-10], outline=(255,255,255), width=4)
    d.text((20, 20), label, fill=(255,255,255))
    d.text((20, h-40), f"{w}x{h}", fill=(255,255,255))
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "JPEG", quality=90)

def sql(v):
    if v is None:
        return "NULL"
    return "'" + str(v).replace("'", "''") + "'"

# Imagens: orientacoes e resolucoes variadas
specs = [
    ("h1", 1200, 800, "Horizontal 1", (200, 80, 60)),
    ("h2", 1920, 1080, "Horizontal 2", (60, 120, 200)),
    ("h3", 800, 600, "Horizontal 3", (80, 160, 80)),
    ("v1", 800, 1200, "Vertical 1", (180, 60, 180)),
    ("v2", 1080, 1920, "Vertical 2", (60, 180, 180)),
    ("v3", 600, 800, "Vertical 3", (200, 180, 60)),
    ("q1", 1080, 1080, "Quadrada 1", (120, 120, 120)),
    ("q2", 800, 800, "Quadrada 2", (160, 100, 60)),
    ("q3", 512, 512, "Quadrada 3", (90, 90, 160)),
]
for key, w, h, label, color in specs:
    make_image(IMAGES / f"{key}.jpg", w, h, label, color)

lines = []
lines.append("PRAGMA foreign_keys=OFF;")
lines.append("BEGIN;")

# Manufacturers
for mid, name, country in [("mfr1","Hot Wheels","EUA"),("mfr2","Matchbox","EUA"),("mfr3","Mini GT","China"),("mfr4","Tomica","Japao")]:
    lines.append(f"INSERT INTO manufacturer (id,name,country,archived_at,created_at,updated_at) VALUES ({sql(mid)},{sql(name)},{sql(country)},NULL,{TS},{TS});")

# Colors
colors = [("c1","Vermelho"),("c2","Azul"),("c3","Verde"),("c4","Preto"),("c5","Branco"),("c6","Amarelo")]
for cid, cname in colors:
    lines.append(f"INSERT INTO color (id,name,hex) VALUES ({sql(cid)},{sql(cname)},NULL);")

# car_model + variant
models = [
    ("m001","mfr1","Nissan Skyline GT-R (R34)","1:64","v001","fp001"),
    ("m002","mfr1","Porsche 911 GT3","1:64","v002","fp002"),
    ("m003","mfr2","Land Rover Defender","1:64","v003","fp003"),
    ("m004","mfr2","Ford Mustang GT","1:64","v004","fp004"),
    ("m005","mfr3","Toyota Supra MK4 Edicao Especial de Colecionador","1:43","v005","fp005"),
    ("m006","mfr3","Honda Civic Type R","1:64","v006","fp006"),
    ("m007","mfr4","Volkswagen Kombi T2 Pickup","1:64","v007","fp007"),
    ("m008","mfr4","Mazda RX-7 FD","1:64","v008","fp008"),
    ("m009","mfr1","Chevrolet Camaro ZL1","1:32","v009","fp009"),
    ("m010","mfr1","Dodge Challenger","1:64","v010","fp010"),
    ("m011","mfr2","BMW M3 E30","1:64","v011","fp011"),
    ("m012","mfr3","Ferrari F40","1:43","v012","fp012"),
]
for mid, mfr, name, scale, vid, fp in models:
    lines.append(f"INSERT INTO car_model (id,manufacturer_id,name,scale,brand_id,real_vehicle_id,body_type,material,country_of_manufacture,notes,archived_at,created_at,updated_at) VALUES ({sql(mid)},{sql(mfr)},{sql(name)},{sql(scale)},NULL,NULL,NULL,NULL,NULL,NULL,NULL,{TS},{TS});")
    color = f"c{ (int(mid[1:])) % 6 + 1 }"
    year = 2020 + (int(mid[1:]) % 5)
    lines.append(f"INSERT INTO variant (id,model_id,fingerprint,series_id,primary_color_id,wheels_type,base_type,decoration,release_year,collection_number,series_number,edition,manufacturer_code,packaging_type,archived_at,created_at,updated_at) VALUES ({sql(vid)},{sql(mid)},{sql(fp)},NULL,{sql(color)},NULL,NULL,NULL,{year},NULL,NULL,NULL,{sql('HW'+mid[1:])},NULL,NULL,{TS},{TS});")

# Exemplares: OWNED, alguns duplicados (mesmo variant)
exemplars = [
    ("e001","v001","HW001","SALE","h1"),       # venda, com foto h
    ("e002","v002","HW002","TRADE","v1"),       # troca, foto v
    ("e003","v003","HW003","BOTH","q1"),        # venda+troca, foto q
    ("e004","v004","HW004","SALE","h2"),        # venda, foto h
    ("e005","v005","HW005","SALE",None),        # venda, sem foto
    ("e006","v006","HW006","TRADE","v2"),       # troca, foto v
    ("e007","v007","HW007","BOTH","q2"),        # venda+troca, foto q (Kombi)
    ("e008","v008","HW008","SALE","h3"),        # venda, foto h
    ("e009","v009","HW009","SALE","v3"),        # venda, foto v, escala 1:32
    ("e010","v010","HW010","TRADE","q3"),       # troca, foto q
    ("e011","v001","HW011","SALE","h1"),        # duplicado do v001 (segundo exemplar)
    ("e012","v002","HW012","BOTH","v1"),        # duplicado do v002
    ("e013","v011","HW013","UNAVAILABLE",None), # indisponivel, sem foto, sem oferta (na verdade UNAVAILABLE oferta)
    ("e014","v012","HW014","SALE","q1"),        # venda, foto q
]
for eid, vid, code, avail, photo_key in exemplars:
    lines.append(f"INSERT INTO exemplar (id,variant_id,internal_code,condition,packaging_condition,location_id,status,notes,row_version,created_at,updated_at) VALUES ({sql(eid)},{sql(vid)},{sql(code)},'SEALED','SEALED',NULL,'OWNED',NULL,0,{TS},{TS});")
    if avail == "UNAVAILABLE":
        # oferta UNAVAILABLE (ainda cria oferta com availability UNAVAILABLE? spec: UNAVAILABLE nao oferece acao)
        lines.append(f"INSERT INTO duplicate_offer (id,exemplar_id,availability,condition,asking_price_cents,notes,created_at,updated_at) VALUES ({sql('o'+eid)},{sql(eid)},'UNAVAILABLE',NULL,NULL,NULL,{TS},{TS});")
    else:
        lines.append(f"INSERT INTO duplicate_offer (id,exemplar_id,availability,condition,asking_price_cents,notes,created_at,updated_at) VALUES ({sql('o'+eid)},{sql(eid)},{sql(avail)},NULL,NULL,NULL,{TS},{TS});")
    if photo_key is not None:
        pid = "p"+eid
        path = f"images/{eid}/{photo_key}.jpg"
        # copiar imagem para o diretorio correspondente sera feito depois; registrar path
        w, h = next(( (s[1], s[2]) for s in specs if s[0]==photo_key ), (800,600))
        lines.append(f"INSERT INTO photo (id,exemplar_id,angle,path,checksum,is_primary,sort_order,width,height,bytes,captured_at,original_path,edit_params,edited_at) VALUES ({sql(pid)},{sql(eid)},'FRONT',{sql(path)},'chk{eid}',1,0,{w},{h},12345,{TS},NULL,NULL,NULL);")

# Exemplar sem oferta (e015): OWNED mas sem duplicate_offer -> nao elegivel
lines.append("INSERT INTO exemplar (id,variant_id,internal_code,condition,packaging_condition,location_id,status,notes,row_version,created_at,updated_at) VALUES ('e015','v010','HW015','SEALED','SEALED',NULL,'OWNED',NULL,0,%d,%d);" % (TS,TS))

lines.append("COMMIT;")

out = ROOT / "seed.sql"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text("\n".join(lines) + "\n")
print("seed.sql gerado:", out)

# Copiar imagens para build/ads-seed/images/<eid>/<key>.jpg
import shutil
for eid, vid, code, avail, photo_key in exemplars:
    if photo_key is not None:
        src = IMAGES / f"{photo_key}.jpg"
        dst = IMAGES / eid / f"{photo_key}.jpg"
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(src, dst)
print("imagens copiadas")
