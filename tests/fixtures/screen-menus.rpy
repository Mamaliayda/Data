# Regression for the reported x-menus.rpy fragments. Not the user's full file.
define EXTRAS_BG = Solid("#123")

screen menu_piece(caption):
    text caption color "#fff" size 24

screen regression_menu(items):
    modal True
    add "gui/mag/paper.png"
    add EXTRAS_BG
    $ rows = max(1, (len(items) + 6) // 7)
    frame:
        xalign 0.5
        yalign 0.5
        padding (12, 12)
        vbox:
            spacing 6
            use menu_piece("Screen regression")
            grid 7 rows:
                allow_underfull True
                for item in items:
                    button:
                        action Return(item)
                        hover_background Solid("#456")
                        text str(item)
            textbutton "Close" action Return("clicked")
    timer 0.25 action Return(rows)
