#!/usr/bin/env python3
# Modifications copyright (c) 2026 Rémi Dutil.
# Contributors:
#     Rémi Dutil (2026) - removed commented-out code

import argparse
from lxml import etree as eTree

def build_lxml(args,filename):
    version_text = f'{args.version}v{args.date}-{args.time}'

    parser = eTree.XMLParser(remove_blank_text=True)
    elementTree = eTree.parse(filename,parser)
    root = elementTree.getroot()
    childrenNode = root.find("children")
    new_version = eTree.SubElement(childrenNode , 'child')
    new_version.attrib['location'] = f'../../releases/{version_text}' # must be str; cannot be an int
    currentChildrenSize = len(childrenNode.getchildren())
    childrenNode.set('size',str(currentChildrenSize) )
    # Write back to file
    write_tree = eTree.ElementTree(root)
    write_tree.write(filename, pretty_print=True, xml_declaration=True, encoding="utf-8")

if __name__ == '__main__':
    parser = argparse.ArgumentParser(
                    prog='ManaDesk Build Script',
                    description='modifies xml as part of the build process',
                    epilog='this python3 script modifies the p2 repo xml as part of the build process')
    parser.add_argument('-d', '--date')
    parser.add_argument('-v', '--version')
    parser.add_argument('-t', '--time')
    args = parser.parse_args()

    # build(args)
    build_lxml(args,'./updates/updates/0.x/compositeArtifacts.xml')
    build_lxml(args,'./updates/updates/0.x/compositeContent.xml')
