
var curSelect;

function init(){
	        $(`[cname]`).on('click' , (e) => {
				console.log("----------onClick----"+$(e.target).parent().attr('cname'));
				var line = $(e.target).parent().find(`[isStroke]`);
				if(curSelect == line){
					return;
				}
				if(curSelect != null && curSelect != line){
					curSelect.removeClass('Select')
				}
				
				line.addClass('Select');
				curSelect = line;
                window.AutelJniCall.SetParam('onComponentClicked',$(e.target).parent().attr('cname'));
        })
}

function setComponentSelected(cbId){
	console.log("----------setComponentSelected----"+cbId);
    var line = $(`[cname=${cbId}]`).find(`[isStroke]`);
    if(curSelect == line){
    	  return;
    }

    if(curSelect != null && curSelect != line){
    	curSelect.removeClass('Select')
    }

    line.addClass('Select');
    curSelect = line;
    window.AutelJniCall.SetParam('onComponentClicked',$(e.target).parent().attr('cname'));
}

init();