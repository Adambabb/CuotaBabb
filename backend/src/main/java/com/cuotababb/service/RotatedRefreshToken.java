package com.cuotababb.service;

import com.cuotababb.entity.User;

 record RotatedRefreshToken(
	    User user,
	    String newRefreshToken
) {
}
