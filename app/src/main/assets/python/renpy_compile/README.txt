Ren'Py compiler subset: upstream tag 8.3.7.25031702, commit b38cc6a5.
Sources: https://github.com/renpy/renpy
Original source headers and MIT grant are preserved in vendor/renpy and LICENSE.
Only imported pure-Python parser/AST/serialization modules are vendored, not the engine.
vc_version.py is generated metadata for this pinned release.
000statements.rpy.py and 000window.rpy.py contain trusted python-early blocks
extracted from common/000statements.rpy and common/000window.rpy, retaining headers.
atl_names.json is the parse-time name table extracted from display/transform.py
and common/000atl.rpy of that same release (Tom Rothamel, MIT).
runtime.py supplies a Python port of lexersupport, explicit non-runtime stubs,
bootstrap, strict supported-node validation and the RPYC2 writer.
The app never executes game Python or calls display/audio/lint callbacks.
Python-future 1.0.0 is packaged by Chaquopy pip, MIT, Ed Schofield and contributors.
Screen support: unmodified upstream sl2/slproperties.py and sldisplayables.py
are now bundled and slparser.init() connects the standard child statements.
Display stand-ins are canonical pickle GLOBAL references, never local _Dummy
instances: the target engine supplies the real class/function when loading RPYC.
This covers standard SL2, not custom screen-language registrations from game code.
