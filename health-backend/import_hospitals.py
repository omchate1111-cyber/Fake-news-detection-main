"""Extract named healthcare facilities from a downloaded OpenStreetMap XML file.

Python 3 standard library only. Accepts .osm or .osm.gz; not .osm.pbf.
Usage: py import_hospitals.py Bombay.osm.gz --output data/hospitals.json
"""
import argparse
import datetime as dt
import gzip
import json
import math
from pathlib import Path
import xml.etree.ElementTree as ET


def objects(path, kinds):
    """Yield top-level OSM objects and release processed XML from memory."""
    opener = gzip.open if path.suffix.lower() == ".gz" else open
    with opener(path, "rb") as source:
        events = ET.iterparse(source, events=("start", "end"))
        _, root = next(events)
        if root.tag != "osm":
            raise ValueError("Input is not OpenStreetMap XML. Download the OSM XML gzip format.")
        for event, element in events:
            if event == "end" and element.tag in ("node", "way", "relation", "bounds"):
                if element.tag in kinds:
                    yield element
                element.clear()
                root.clear()


def tags(element):
    return {x.attrib["k"]: x.attrib.get("v", "") for x in element.findall("tag") if "k" in x.attrib}


def facility(element, data):
    kind = data.get("amenity", "")
    if kind not in ("hospital", "clinic"):
        kind = data.get("healthcare", "")
    name = (data.get("name") or data.get("name:en") or "").strip()
    if kind not in ("hospital", "clinic") or not name:
        return None
    address = data.get("addr:full", "").strip() or ", ".join(
        data[k].strip()
        for k in ("addr:housenumber", "addr:street", "addr:suburb", "addr:city", "addr:postcode")
        if data.get(k, "").strip()
    )
    return {
        "id": element.tag + "/" + element.attrib["id"],
        "name": name,
        "type": "Hospital" if kind == "hospital" else "Clinic",
        "address": address,
        "phone": (data.get("contact:phone") or data.get("phone") or "").strip(),
    }


def coordinates(element):
    try:
        lat, lng = float(element.attrib["lat"]), float(element.attrib["lon"])
    except (KeyError, ValueError):
        return None
    if not math.isfinite(lat) or not math.isfinite(lng) or abs(lat) > 90 or abs(lng) > 180:
        return None
    return lat, lng


def refs(element):
    return tuple(x.attrib["ref"] for x in element.findall("nd") if "ref" in x.attrib)


def center(node_refs, points):
    """Bounding-box midpoint; approximate mapped area, not exact entrance."""
    if not node_refs or any(ref not in points for ref in node_refs):
        return None
    coords = [points[ref] for ref in node_refs]
    return ((min(p[0] for p in coords) + max(p[0] for p in coords)) / 2,
            (min(p[1] for p in coords) + max(p[1] for p in coords)) / 2)


def build(path):
    facilities = {}
    way_refs = {}
    way_candidates = {}
    relation_candidates = {}

    print("Pass 1: finding named hospitals and clinics...")
    for e in objects(path, {"node", "way", "relation"}):
        # Most OSM nodes/ways have no relevant tags.
        if e.find("tag") is None:
            continue
        data = tags(e)
        hit = facility(e, data)
        if hit is None:
            continue
        if e.tag == "node":
            point = coordinates(e)
            if point is not None:
                hit["lat"], hit["lng"] = point
                facilities[hit["id"]] = hit
        elif e.tag == "way":
            key = e.attrib["id"]
            way_refs[key] = refs(e)
            way_candidates[key] = hit
        elif data.get("type") in ("multipolygon", "boundary"):
            outer = tuple(m.attrib["ref"] for m in e.findall("member")
                          if m.attrib.get("type") == "way" and m.attrib.get("role", "") in ("", "outer")
                          and "ref" in m.attrib)
            if outer:
                relation_candidates[e.attrib["id"]] = (hit, outer)

    needed_ways = {key for _, outer in relation_candidates.values() for key in outer}
    remaining = needed_ways.difference(way_refs)
    if remaining:
        print("Pass 2: collecting area boundary references...")
        for e in objects(path, {"way"}):
            key = e.attrib["id"]
            if key in remaining:
                way_refs[key] = refs(e)
                remaining.remove(key)
                if not remaining:
                    break

    needed_points = {ref for node_refs in way_refs.values() for ref in node_refs}
    points = {}
    if needed_points:
        print("Pass 3: locating mapped area vertices...")
        for e in objects(path, {"node"}):
            key = e.attrib["id"]
            if key in needed_points:
                point = coordinates(e)
                if point is not None:
                    points[key] = point
                    if len(points) == len(needed_points):
                        break

    for key, hit in way_candidates.items():
        point = center(way_refs.get(key, ()), points)
        if point is not None:
            hit["lat"], hit["lng"] = point
            facilities[hit["id"]] = hit

    for key, (hit, outer) in relation_candidates.items():
        if any(w not in way_refs or not way_refs[w] for w in outer):
            continue
        node_refs = tuple(ref for w in outer for ref in way_refs[w])
        point = center(node_refs, points)
        if point is not None:
            hit["lat"], hit["lng"] = point
            facilities[hit["id"]] = hit

    return sorted(facilities.values(), key=lambda d: d["id"])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=Path, help="Downloaded .osm or .osm.gz file")
    parser.add_argument("--output", type=Path, default=Path("data/hospitals.json"))
    args = parser.parse_args()
    if not args.input.is_file():
        parser.error(f"Download the OSM XML gzip file first: {args.input}")
    if args.input.suffix.lower() not in (".osm", ".gz"):
        parser.error("Please use OSM XML gzip (.osm.gz), not PBF or ZIP.")
    try:
        facilities = build(args.input)
    except (OSError, ValueError, ET.ParseError, KeyError) as exc:
        parser.exit(1, f"Import failed: {exc}\n")
    if not facilities:
        parser.exit(1, "No named hospitals/clinics found; existing dataset was not replaced.\n")
    dataset = {
        "source": "OpenStreetMap",
        "sourceFile": args.input.name,
        "license": "ODbL",
        "attribution": "© OpenStreetMap contributors",
        "importedAtUtc": dt.datetime.now(dt.timezone.utc).isoformat().replace("+00:00", "Z"),
        "facilities": facilities,
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    temp_path = args.output.with_suffix(args.output.suffix + ".tmp")
    temp_path.write_text(json.dumps(dataset, ensure_ascii=False, indent=2), encoding="utf-8")
    temp_path.replace(args.output)
    print(f"Imported {len(facilities)} mapped hospitals/clinics.")
    print(f"Saved file: {args.output.resolve()}")
    print("This is a local OSM snapshot, not live or verified healthcare availability.")


if __name__ == "__main__":
    main()
